package com.runeglass.runelite;

import com.google.gson.Gson;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import okhttp3.OkHttpClient;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class BankCaptureLifecycleTest
{
	private static final Instant NOW = Instant.parse("2026-10-07T12:00:00Z");
	private MockWebServer server;
	private ScheduledExecutorService executor;
	private SemanticSnapshotClient<BankSnapshot> transport;
	private RuneGlassPlugin plugin;
	private boolean masterEnabled;
	private CountDownLatch retryScheduled;
	private final BlockingQueue<SemanticSnapshotClient.Failure> failures = new LinkedBlockingQueue<>();

	@Before
	public void setUp() throws Exception
	{
		server = new MockWebServer();
		server.start();
		executor = Executors.newSingleThreadScheduledExecutor();
		OkHttpClient http = new OkHttpClient();
		Gson gson = new Gson();
		Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
		transport = new SemanticSnapshotClient<>(http, gson, executor, server.url("/"), clock, 1, () -> 0L,
			"runelite/v1/bank", BankSnapshot::payload);
		plugin = new RuneGlassPlugin();
		masterEnabled = true;
		RuneGlassConfig config = (RuneGlassConfig) Proxy.newProxyInstance(RuneGlassConfig.class.getClassLoader(), new Class<?>[]{RuneGlassConfig.class}, (proxy, method, args) ->
		{
			if ("syncEnabled".equals(method.getName())) return masterEnabled;
			throw new AssertionError("Unexpected config read " + method.getName());
		});
		setField("config", config);
		setField("bankClient", transport);
		setField("pairingClient", new PairingClient(http, gson, executor, server.url("/"), clock));
		setField("snapshotClient", new SnapshotClient(http, gson, executor, server.url("/"), clock, 1, () -> 0L));
		retryScheduled = new CountDownLatch(1);
		transport.connect(new PairingClient.Credentials("pcn_" + "c".repeat(43), "r".repeat(43)),
			new SyncContext("0b54873e-c169-4de7-9bd0-abc879f84d2f", "Fixture", "regular", "standard", "1.2.0", "1.13.1", 231),
			new SemanticSnapshotClient.Listener()
			{
				@Override public void onAccepted(Instant serverTime) {}
				@Override public void onRetryScheduled() { retryScheduled.countDown(); }
			@Override public void onFailure(SemanticSnapshotClient.Failure failure) { failures.add(failure); }
			});
	}

	@After
	public void tearDown() throws Exception
	{
		transport.discard();
		executor.shutdownNow();
		server.shutdown();
	}

	@Test
	public void oversizeUtf8PayloadNeverLeavesTheClient() throws Exception
	{
		transport.discard();
		transport = new SemanticSnapshotClient<>(new OkHttpClient(), new Gson(), executor, server.url("/"),
			Clock.fixed(NOW, ZoneOffset.UTC), 1, () -> 0L, "runelite/v1/bank", BankSnapshot::payload, 512);
		transport.connect(new PairingClient.Credentials("pcn_" + "c".repeat(43), "r".repeat(43)),
			new SyncContext("0b54873e-c169-4de7-9bd0-abc879f84d2f", "Fixture", "regular", "standard", "1.2.0", "1.13.3", 231),
			new SemanticSnapshotClient.Listener()
			{
				@Override public void onAccepted(Instant serverTime) {}
				@Override public void onRetryScheduled() {}
				@Override public void onFailure(SemanticSnapshotClient.Failure failure) { failures.add(failure); }
			});
		assertTrue(transport.publish(snapshot()));
		assertEquals(SemanticSnapshotClient.Failure.REJECTED_SNAPSHOT, failures.poll(3, TimeUnit.SECONDS));
		assertEquals(0, server.getRequestCount());
		assertFalse(transport.isConnected());
	}

	@Test
	public void masterOffDiscardsAnAlreadyQueuedRetry() throws Exception
	{
		queueRetry();
		masterEnabled = false;
		invoke("handleConfigChanged", String.class, "syncEnabled");
		assertDiscarded();
	}

	@Test
	public void profileSwitchDiscardsAnAlreadyQueuedRetry() throws Exception
	{
		queueRetry();
		invoke("finishSession", SnapshotReason.class, SnapshotReason.PROFILE_SWITCH);
		assertDiscarded();
	}

	@Test
	public void profileBecomingReadyRestartsThePreviouslyUnboundSession() throws Exception
	{
		assertFalse(plugin.needsProfileRestart(null));
		assertTrue(plugin.needsProfileRestart("ready-profile"));
		setField("activeProfileKey", "ready-profile");
		assertFalse(plugin.needsProfileRestart("ready-profile"));
		assertTrue(plugin.needsProfileRestart("other-profile"));
		assertTrue(plugin.needsProfileRestart(null));
	}

	private void queueRetry() throws Exception
	{
		server.enqueue(new MockResponse().setResponseCode(429).setHeader("Retry-After", "1"));
		assertTrue(transport.publish(snapshot()));
		assertTrue(server.takeRequest(3, TimeUnit.SECONDS) != null);
		assertTrue(retryScheduled.await(3, TimeUnit.SECONDS));
		BankCapture capture = (BankCapture) getField("bankCapture");
		capture.observe(snapshot(), true);
	}

	private void assertDiscarded() throws Exception
	{
		assertFalse(transport.publish(snapshot()));
		assertNull(server.takeRequest(1200, TimeUnit.MILLISECONDS));
		BankCapture capture = (BankCapture) getField("bankCapture");
		assertFalse(capture.poll(true).isPresent());
	}

	private BankSnapshot snapshot()
	{
		return new BankSnapshot(NOW, java.util.List.of(new BankItem(0, 995, "Coins", 50, false, true, false, true, 0)));
	}

	private void invoke(String name, Class<?> type, Object argument) throws Exception
	{
		Method method = RuneGlassPlugin.class.getDeclaredMethod(name, type);
		method.setAccessible(true);
		method.invoke(plugin, argument);
	}

	private void setField(String name, Object value) throws Exception
	{
		Field field = RuneGlassPlugin.class.getDeclaredField(name);
		field.setAccessible(true);
		field.set(plugin, value);
	}

	private Object getField(String name) throws Exception
	{
		Field field = RuneGlassPlugin.class.getDeclaredField(name);
		field.setAccessible(true);
		return field.get(plugin);
	}
}
