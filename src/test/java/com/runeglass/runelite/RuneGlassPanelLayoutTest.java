package com.runeglass.runelite;

import java.awt.Component;
import java.awt.Container;
import java.awt.FontMetrics;
import java.awt.Insets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import net.runelite.client.ui.PluginPanel;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class RuneGlassPanelLayoutTest
{
	@Test
	public void allSyncStatesFitTheStandardRuneLiteSidebarWidth() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			RuneGlassPanel panel = new RuneGlassPanel(() -> { }, () -> { }, () -> { });
			panel.setSize(PluginPanel.PANEL_WIDTH, 700);

			List<Runnable> states = new ArrayList<>();
			states.add(panel::showReady);
			states.add(panel::showConnected);
			states.add(() -> panel.showUploading(8));
			states.add(() -> panel.showSynced(Instant.parse("2026-08-24T14:15:00Z")));
			states.add(panel::showRetrying);
			states.add(() -> panel.showBankStatus("Bank upload delayed. Retrying the last observed bank; opening RuneGlass cannot refresh it."));
			states.add(() -> panel.showDropStatus("Drops waiting to retry. 10000 drop events saved locally, waiting to sync. Some local records need attention and have not been uploaded. Some drops in this session could not be saved."));
			states.add(() -> panel.showFailure(PairingClient.Failure.CONNECTION_LIMIT));
			states.add(() -> panel.showSnapshotFailure(
				SnapshotClient.Failure.BINDING_MISMATCH));
			for (SyncPause reason : SyncPause.values())
			{
				states.add(() -> panel.showSyncPaused(reason));
			}

			for (Runnable state : states)
			{
				state.run();
				layoutTree(panel);
				assertReadable(panel);
			}
		});
	}

	@Test
	public void connectionLimitExplainsHowToRecover() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			RuneGlassPanel panel = new RuneGlassPanel(() -> { }, () -> { }, () -> { });
			panel.showFailure(PairingClient.Failure.CONNECTION_LIMIT);
			String detail = descendants(panel, JTextArea.class).stream()
				.map(JTextArea::getText)
				.reduce("", (left, right) -> left + " " + right);
			assertTrue(detail.contains("connection limit"));
			assertTrue(detail.contains("disconnect an unused client"));
			assertTrue(detail.contains("generate a new code"));
			assertFalse(detail.contains("Check your connection"));
		});
	}

	@Test
	public void pausedSyncKeepsTheConnectionAndOffersRetryOrForget() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			RuneGlassPanel panel = new RuneGlassPanel(() -> { }, () -> { }, () -> { });
			for (SyncPause reason : SyncPause.values())
			{
				panel.showSyncPaused(reason);
				String detail = descendants(panel, JTextArea.class).stream()
					.map(JTextArea::getText)
					.reduce("", (left, right) -> left + " " + right);
				assertTrue(detail, detail.contains("This connection is kept"));
				assertFalse(detail, detail.contains("Pair again"));
				List<String> visibleButtons = new ArrayList<>();
				for (JButton button : descendants(panel, JButton.class))
				{
					if (button.isVisible() && button.isEnabled())
					{
						visibleButtons.add(button.getText());
					}
				}
				assertEquals(List.of("Retry sync", "Forget client"), visibleButtons);
			}
			panel.showConnected();
			assertTrue(descendants(panel, JButton.class).stream().anyMatch(button -> "Sync now".equals(button.getText())));
		});
	}

	private static void assertReadable(RuneGlassPanel panel)
	{
		List<JTextArea> textAreas = descendants(panel, JTextArea.class);
		assertEquals(4, textAreas.size());
		for (JTextArea textArea : textAreas)
		{
			assertTrue("Text must use the sidebar width", textArea.getWidth() >= 190);
			assertTrue(
				"Text must not be vertically clipped",
				textArea.getHeight() >= textArea.getPreferredSize().height);
		}

		for (JButton button : descendants(panel, JButton.class))
		{
			if (!button.isVisible())
			{
				continue;
			}
			FontMetrics metrics = button.getFontMetrics(button.getFont());
			Insets insets = button.getInsets();
			int requiredButtonWidth = metrics.stringWidth(button.getText())
				+ insets.left
				+ insets.right;
			assertTrue("Button label must fit", button.getWidth() >= requiredButtonWidth);
		}

		List<JLabel> labels = descendants(panel, JLabel.class);
		assertFalse(labels.isEmpty());
		JLabel title = labels.stream()
			.filter(label -> "RuneGlass".equals(label.getText()))
			.findFirst()
			.orElseThrow(AssertionError::new);
		assertTrue(
			"Title must fit without ellipsis",
			title.getWidth() >= title.getPreferredSize().width);
	}

	private static void layoutTree(Container container)
	{
		container.doLayout();
		for (Component component : container.getComponents())
		{
			if (component instanceof Container)
			{
				layoutTree((Container) component);
			}
		}
	}

	private static <T extends Component> List<T> descendants(Container root, Class<T> type)
	{
		List<T> matches = new ArrayList<>();
		for (Component component : root.getComponents())
		{
			if (type.isInstance(component))
			{
				matches.add(type.cast(component));
			}
			if (component instanceof Container)
			{
				matches.addAll(descendants((Container) component, type));
			}
		}
		return matches;
	}
}
