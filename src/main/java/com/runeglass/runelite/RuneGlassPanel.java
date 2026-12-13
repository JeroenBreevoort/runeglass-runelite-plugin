package com.runeglass.runelite;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Objects;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;

final class RuneGlassPanel extends PluginPanel
{
	private static final long serialVersionUID = 1L;
	private static final Color GOLD = new Color(212, 175, 55);
	private static final String SYNC_NOW = "Sync now";
	private static final String RETRY_SYNC = "Retry sync";
	private static final DateTimeFormatter EXPIRY_FORMAT = DateTimeFormatter
		.ofPattern("HH:mm")
		.withZone(ZoneId.systemDefault());

	private final transient Runnable startPairing;
	private final transient Runnable stopPairing;
	private final transient Runnable manualSync;
	private final JLabel statusLabel = new JLabel();
	private final JLabel codeLabel = new JLabel("—", SwingConstants.CENTER);
	private final JTextArea detailText = textArea("", 5);
	private final JTextArea bankStatusText = textArea("Bank sync needs RuneGlass sync enabled and a paired character. Open your bank in game to import its items.", 5);
	private final JTextArea dropStatusText = textArea("Drop history is off. Enable RuneGlass sync in plugin configuration to save 50K+ stacks and notable rewards.", 10);
	private final JButton actionButton = new JButton();
	private final JButton manualButton = new JButton(SYNC_NOW);

	private boolean stopAction;
	private boolean dropCaptureAvailable = true;
	private String dropStatus = "Drop history is off. Enable RuneGlass sync in plugin configuration to save 50K+ stacks and notable rewards.";

	RuneGlassPanel(Runnable startPairing, Runnable stopPairing, Runnable manualSync)
	{
		this.startPairing = Objects.requireNonNull(startPairing, "startPairing");
		this.stopPairing = Objects.requireNonNull(stopPairing, "stopPairing");
		this.manualSync = Objects.requireNonNull(manualSync, "manualSync");
		setLayout(new BorderLayout());
		setBackground(ColorScheme.DARK_GRAY_COLOR);

		JPanel content = new JPanel();
		content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
		content.setBackground(ColorScheme.DARK_GRAY_COLOR);
		content.setBorder(BorderFactory.createEmptyBorder(4, 2, 12, 2));

		JLabel title = new JLabel("RuneGlass");
		title.setAlignmentX(LEFT_ALIGNMENT);
		title.setForeground(Color.WHITE);
		title.setFont(FontManager.getDefaultBoldFont().deriveFont(18f));
		content.add(title);
		content.add(Box.createRigidArea(new Dimension(0, 6)));

		JTextArea intro = textArea(
			"Connect this RuneLite profile to a RuneGlass character. "
				+ "Your RuneScape login is never shared.",
			4);
		content.add(intro);
		content.add(Box.createRigidArea(new Dimension(0, 14)));

		statusLabel.setAlignmentX(LEFT_ALIGNMENT);
		statusLabel.setForeground(GOLD);
		statusLabel.setFont(FontManager.getDefaultBoldFont());
		content.add(statusLabel);
		content.add(Box.createRigidArea(new Dimension(0, 8)));

		codeLabel.setAlignmentX(LEFT_ALIGNMENT);
		codeLabel.setMinimumSize(new Dimension(0, 50));
		codeLabel.setPreferredSize(new Dimension(0, 50));
		codeLabel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));
		codeLabel.setOpaque(true);
		codeLabel.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		codeLabel.setForeground(Color.WHITE);
		codeLabel.setFont(new Font(Font.MONOSPACED, Font.BOLD, 22));
		codeLabel.setBorder(BorderFactory.createCompoundBorder(
			BorderFactory.createLineBorder(ColorScheme.BORDER_COLOR),
			BorderFactory.createEmptyBorder(8, 8, 8, 8)));
		content.add(codeLabel);
		content.add(Box.createRigidArea(new Dimension(0, 10)));

		detailText.setAlignmentX(LEFT_ALIGNMENT);
		content.add(detailText);
		content.add(Box.createRigidArea(new Dimension(0, 14)));

		manualButton.setAlignmentX(LEFT_ALIGNMENT);
		manualButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
		manualButton.setFont(FontManager.getDefaultBoldFont());
		manualButton.setFocusPainted(false);
		manualButton.addActionListener(event -> this.manualSync.run());
		content.add(manualButton);
		content.add(Box.createRigidArea(new Dimension(0, 8)));

		actionButton.setAlignmentX(LEFT_ALIGNMENT);
		actionButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
		actionButton.setFont(FontManager.getDefaultBoldFont());
		actionButton.setFocusPainted(false);
		actionButton.addActionListener(event ->
		{
			if (stopAction)
			{
				stopPairing.run();
			}
			else
			{
				startPairing.run();
			}
		});
		content.add(actionButton);
		content.add(Box.createRigidArea(new Dimension(0, 14)));
		content.add(dropStatusText);
		content.add(Box.createRigidArea(new Dimension(0, 14)));
		content.add(bankStatusText);
		add(content, BorderLayout.NORTH);
		showSyncDisabled();
	}

	void showDropStatus(String status)
	{
		onEdt(() -> { dropStatus = status; updateDropStatus(); });
	}

	void showBankStatus(String status)
	{
		onEdt(() -> { bankStatusText.setText(status); revalidate(); repaint(); });
	}

	void showDropCaptureAvailable(boolean available)
	{
		onEdt(() -> { dropCaptureAvailable = available; updateDropStatus(); });
	}

	private void updateDropStatus()
	{
		dropStatusText.setText((dropCaptureAvailable ? "" : "Enable Loot Tracker to capture new qualifying drops. ") + dropStatus);
		revalidate();
		repaint();
	}

	void showSyncDisabled()
	{
		showBankStatus("Sync is off. Enable it and accept the sharing warning, including bank items. Bank contents sync only after you open your bank in game.");
		onEdt(() -> update(
			"Sync is off",
			"—",
			"Enable RuneGlass sync in the plugin configuration before pairing.",
			"Generate code",
			false,
			false,
			false,
			false));
	}

	void showLoggedOut()
	{
		onEdt(() -> update(
			"Log in first",
			"—",
			"Pairing is available only for the profile currently logged in to RuneLite.",
			"Generate code",
			false,
			false,
			false,
			false));
	}

	void showReady()
	{
		onEdt(() -> update(
			"Ready to pair",
			"—",
			"Generate a temporary code, then approve it in Settings → RuneLite Sync.",
			"Generate code",
			true,
			false,
			false,
			false));
	}

	void showStarting()
	{
		onEdt(() -> update(
			"Creating a secure code…",
			"—",
			"Opening a short-lived pairing request. No RuneScape login details are sent.",
			"Cancel",
			true,
			true,
			false,
			false));
	}

	void showCode(String userCode, Instant expiresAt)
	{
		Objects.requireNonNull(userCode, "userCode");
		Objects.requireNonNull(expiresAt, "expiresAt");
		onEdt(() -> update(
			"Approve this code in RuneGlass",
			userCode,
			"Open Settings → RuneLite Sync in the app. This code expires at "
				+ EXPIRY_FORMAT.format(expiresAt)
				+ ".",
			"Cancel",
			true,
			true,
			false,
			false));
	}

	void showConnected()
	{
		onEdt(() -> update(
			"Connected",
			"CONNECTED",
			"Waiting for a complete skills snapshot. This connection is saved only for the current RuneLite profile.",
			"Forget client",
			true,
			true,
			true,
			true));
	}

	void showUploading(int recordCount)
	{
		String detail = recordCount == 1
			? "Sending one complete skills and XP snapshot to RuneGlass."
			: "Sending " + recordCount + " complete skills and XP snapshots to RuneGlass.";
		onEdt(() -> update(
			"Connected · syncing",
			"SYNCING",
			detail,
			"Forget client",
			true,
			true,
			true,
			false));
	}

	void showSynced(Instant serverTime)
	{
		Objects.requireNonNull(serverTime, "serverTime");
		onEdt(() -> update(
			"Connected · up to date",
			"SYNCED",
			"Last sync at " + EXPIRY_FORMAT.format(serverTime)
				+ ". Revoke access at any time in RuneGlass Settings.",
			"Forget client",
			true,
			true,
			true,
			true));
	}

	void showRetrying()
	{
		onEdt(() -> update(
			"Connected · waiting to retry",
			"WAITING",
			"RuneGlass is temporarily unavailable. Unsent snapshots are retained locally and retry automatically.",
			"Forget client",
			true,
			true,
			true,
			false));
	}

	void showSnapshotFailure(SnapshotClient.Failure failure)
	{
		Objects.requireNonNull(failure, "failure");
		String detail;
		switch (failure)
		{
			case INVALID_CONNECTION:
				detail = "This connection is no longer valid. Disconnect it in RuneGlass and pair again.";
				break;
			case BINDING_MISMATCH:
				detail = "The logged-in profile does not match the approved character. Sync stopped safely.";
				break;
			case UNSUPPORTED_PROFILE:
				detail = "RuneGlass Sync currently supports standard-profile worlds only.";
				break;
			case REJECTED_BATCH:
				detail = "RuneGlass rejected this snapshot without replacing stored progress. Pair again before retrying.";
				break;
			default:
				detail = "RuneGlass returned an unexpected response. Sync stopped safely.";
				break;
		}
		String finalDetail = detail;
		onEdt(() -> update(
			"Sync stopped",
			"NOT SYNCED",
			finalDetail,
			"Generate code",
			true,
			false,
			false,
			false));
	}

	void showSyncPaused(SyncPause reason)
	{
		Objects.requireNonNull(reason, "reason");
		String detail;
		switch (reason)
		{
			case UNSUPPORTED_PROFILE:
				detail = "RuneGlass Sync supports standard-profile worlds only, so nothing was saved. "
					+ "This connection is kept. Switch to a standard world, then retry.";
				break;
			case CHARACTER_UNAVAILABLE:
				detail = "RuneGlass could not read the logged-in character, so nothing was sent. "
					+ "This connection is kept. Retry once the character has loaded.";
				break;
			default:
				detail = "This character does not match the one approved in RuneGlass, so nothing was saved. "
					+ "This connection is kept. Log in to that character or fix it in RuneGlass, then retry.";
				break;
		}
		String finalDetail = detail;
		onEdt(() -> update(
			"Sync paused",
			"PAUSED",
			finalDetail,
			"Forget client",
			true,
			true,
			true,
			true,
			RETRY_SYNC));
	}

	void showQuestPaused()
	{
		onEdt(() -> update("Connected · quest sync paused", "PARTIAL",
			"Skills and XP remain connected. Log out and back in to resume quest updates.",
			"Forget client", true, true, true, true));
	}

	void showDiaryPaused()
	{
		onEdt(() -> update("Connected · diary sync paused", "PARTIAL",
			"Skills and XP remain connected. Log out and back in to resume diary updates.",
			"Forget client", true, true, true, true));
	}

	void showSlayerPaused()
	{
		onEdt(() -> update("Connected · Slayer sync paused", "PARTIAL",
			"Skills and XP remain connected. Log out and back in to resume Slayer updates.",
			"Forget client", true, true, true, true));
	}

	void showBirdHousePaused()
	{
		onEdt(() -> update(
			"Connected · bird house sync paused",
			"PARTIAL",
			"Skills and XP remain connected. Log out and back in to resume bird house updates.",
			"Forget client",
			true,
			true,
			true,
			true));
	}

	void showFarmingPatchPaused()
	{
		onEdt(() -> update(
			"Connected · farming sync paused",
			"PARTIAL",
			"Skills, XP, and other timers remain connected. Log out and back in to resume farming updates.",
			"Forget client",
			true,
			true,
			true,
			true));
	}

	void showFailure(PairingClient.Failure failure)
	{
		Objects.requireNonNull(failure, "failure");
		String detail;
		switch (failure)
		{
			case CONNECTION_LIMIT:
				detail = "The RuneLite connection limit has been reached. Open RuneGlass Settings → RuneLite Sync, disconnect an unused client, then generate a new code. If this continues, contact RuneGlass support.";
				break;
			case AUTHORIZATION_DENIED:
				detail = "RuneGlass denied this pairing request. Generate a new code to try again.";
				break;
			case EXPIRED:
				detail = "The pairing code expired. Generate a new code to try again.";
				break;
			case PROTOCOL_ERROR:
				detail = "RuneGlass returned an unexpected response. Pairing stopped safely.";
				break;
			default:
				detail = "RuneGlass could not complete pairing. Check your connection and try again.";
				break;
		}
		String finalDetail = detail;
		onEdt(() -> update(
			"Pairing stopped",
			"—",
			finalDetail,
			"Generate code",
			true,
			false,
			false,
			false));
	}

	private void update(
		String status,
		String code,
		String detail,
		String action,
		boolean enabled,
		boolean actionStops,
		boolean manualVisible,
		boolean manualEnabled)
	{
		update(status, code, detail, action, enabled, actionStops, manualVisible, manualEnabled, SYNC_NOW);
	}

	private void update(
		String status,
		String code,
		String detail,
		String action,
		boolean enabled,
		boolean actionStops,
		boolean manualVisible,
		boolean manualEnabled,
		String manualLabel)
	{
		manualButton.setText(manualLabel);
		statusLabel.setText(status);
		codeLabel.setText(code);
		detailText.setText(detail);
		actionButton.setText(action);
		actionButton.setEnabled(enabled);
		manualButton.setVisible(manualVisible);
		manualButton.setEnabled(manualEnabled);
		stopAction = actionStops;
		revalidate();
		repaint();
	}

	private static JTextArea textArea(String text, int rows)
	{
		JTextArea area = new JTextArea(text);
		area.setEditable(false);
		area.setFocusable(false);
		area.setLineWrap(true);
		area.setWrapStyleWord(true);
		area.setOpaque(false);
		area.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
		area.setFont(FontManager.getDefaultFont());
		area.setBorder(null);
		area.setRows(rows);
		area.setColumns(1);
		area.setAlignmentX(LEFT_ALIGNMENT);
		int preferredHeight = area.getPreferredSize().height;
		area.setMinimumSize(new Dimension(0, preferredHeight));
		area.setPreferredSize(new Dimension(0, preferredHeight));
		area.setMaximumSize(new Dimension(Integer.MAX_VALUE, preferredHeight));
		return area;
	}

	private static void onEdt(Runnable update)
	{
		if (SwingUtilities.isEventDispatchThread())
		{
			update.run();
		}
		else
		{
			SwingUtilities.invokeLater(update);
		}
	}
}
