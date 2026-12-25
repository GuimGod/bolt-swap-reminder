/*
 * Copyright (c) 2026, GuimGod
 * All rights reserved. Licensed under the BSD 2-Clause License (see LICENSE).
 */
package com.boltswapreminder;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;
import net.runelite.api.Client;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.events.ConfigChanged;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Protocol;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;
import org.junit.Assume;
import org.junit.Test;

public class ReportWindowTest
{
	@Test
	public void theReportCarriesTheWordsThePluginAndWhatTheGameShowed()
	{
		String body = ReportWindow.body("  it asks for the wrong thing  ", "Monster: Kraken (id 494)\n");
		assertTrue(body.contains("it asks for the wrong thing\n"));
		assertTrue(body.contains("**Plugin:** " + ReportWindow.PLUGIN + "\n"));
		assertTrue(body.endsWith("Monster: Kraken (id 494)\n"));
	}

	@Test
	public void withNothingWrittenItSaysSo()
	{
		assertTrue(ReportWindow.body("  ", null).contains("(nothing written)"));
	}

	@Test
	public void theLinkOpensANewIssueOnThePluginsRepositoryAndFitsInALink()
	{
		StringBuilder longBody = new StringBuilder();
		for (int i = 0; i < 900; i++)
		{
			longBody.append("a line of it\n");
		}
		String link = ReportWindow.link("wrong & odd", longBody.toString());
		assertTrue(link.startsWith("https://github.com/" + ReportWindow.REPOSITORY + "/issues/new?title=wrong%20%26%20odd&body="));
		assertTrue(link.contains("Cut%20short"));
		assertTrue(link.length() < 12000);
		assertEquals(-1, link.indexOf(' '));
	}

	/** The button and the words of a window's content, by what they are. */
	private static <C> C find(Container in, Class<C> type, String text)
	{
		for (Component c : in.getComponents())
		{
			C found = type.isInstance(c) && (text == null ? ((JTextArea) c).isEditable() : text.equals(((JButton) c).getText()))
				? type.cast(c) : c instanceof Container ? find((Container) c, type, text) : null;
			if (found != null)
			{
				return found;
			}
		}
		return null;
	}

	/** "Send the report" is on only with something written, and while no report is on its way. */
	@Test
	public void sendWaitsForWords() throws Exception
	{
		final List<Callback> asked = new ArrayList<>();
		final Call[] calls = {null};
		OkHttpClient http = new OkHttpClient()
		{
			@Override
			public Call newCall(Request request)
			{
				calls[0] = (Call) Proxy.newProxyInstance(Call.class.getClassLoader(), new Class<?>[]{Call.class}, (p, m, a) ->
				{
					if (m.getName().equals("enqueue"))
					{
						asked.add((Callback) a[0]);
					}
					return null;
				});
				return calls[0];
			}
		};
		final JPanel[] window = new JPanel[1];
		SwingUtilities.invokeAndWait(() -> window[0] = ReportWindow.content("Kraken", "Monster: Kraken (id 494)\n", http, () -> { }));
		final JButton send = find(window[0], JButton.class, "Send the report");
		final JTextArea words = find(window[0], JTextArea.class, null);
		assertFalse("nothing written", send.isEnabled());
		assertEquals(ReportWindow.WRITE_FIRST, send.getToolTipText());
		SwingUtilities.invokeAndWait(() -> words.setText("  \n "));
		assertFalse("only spaces", send.isEnabled());
		SwingUtilities.invokeAndWait(() -> words.setText("it is wrong"));
		assertTrue("written", send.isEnabled());
		assertNull(send.getToolTipText());
		SwingUtilities.invokeAndWait(() -> words.setText(""));
		assertFalse("taken out", send.isEnabled());
		SwingUtilities.invokeAndWait(() ->
		{
			words.setText("it is wrong");
			send.doClick(0);
			words.append(", still");
		});
		assertEquals(1, asked.size());
		assertFalse("written into while it goes", send.isEnabled());
		asked.get(0).onFailure(calls[0], new IOException("no line"));
		SwingUtilities.invokeAndWait(() -> { });
		assertTrue("it did not go: again", send.isEnabled());
		SwingUtilities.invokeAndWait(() -> send.doClick(0));
		asked.get(1).onResponse(calls[0], new Response.Builder().request(new Request.Builder().url("http://localhost/").build())
			.protocol(Protocol.HTTP_1_1).code(200).message("OK").body(ResponseBody.create(null, "")).build());
		SwingUtilities.invokeAndWait(() -> { });
		assertFalse("sent", send.isEnabled());
		SwingUtilities.invokeAndWait(() -> words.setText("another thing"));
		assertTrue("something else", send.isEnabled());
		assertEquals(2, asked.size());
	}

	/** Words added after the click are not in the report that went: they stay in the window, to be sent. */
	@Test
	public void whatIsWrittenWhileAReportIsOnItsWayIsNotLost() throws Exception
	{
		final List<Callback> asked = new ArrayList<>();
		OkHttpClient http = new OkHttpClient()
		{
			@Override
			public Call newCall(Request request)
			{
				return (Call) Proxy.newProxyInstance(Call.class.getClassLoader(), new Class<?>[]{Call.class}, (p, m, a) ->
				{
					if (m.getName().equals("enqueue"))
					{
						asked.add((Callback) a[0]);
					}
					return null;
				});
			}
		};
		final JPanel[] window = new JPanel[1];
		SwingUtilities.invokeAndWait(() -> window[0] = ReportWindow.content("Kraken", "Monster: Kraken (id 494)\n", http, () -> { }));
		final JButton send = find(window[0], JButton.class, "Send the report");
		final JTextArea words = find(window[0], JTextArea.class, null);
		SwingUtilities.invokeAndWait(() ->
		{
			words.setText("it is wrong");
			send.doClick(0);
			words.append(", and the ring too");
		});
		for (int sent = 0; sent < 2; sent++)
		{
			asked.get(sent).onResponse(null, new Response.Builder().request(new Request.Builder().url("http://localhost/").build())
				.protocol(Protocol.HTTP_1_1).code(200).message("OK").body(ResponseBody.create(null, "")).build());
			SwingUtilities.invokeAndWait(() -> { });
			assertEquals("the rest has not gone until the second one", sent == 0, send.isEnabled());
			assertEquals(sent == 0, window[0].getClientProperty("unsent"));
			if (sent == 0)
			{
				SwingUtilities.invokeAndWait(() -> send.doClick(0));
			}
		}
		assertEquals("it is wrong, and the ring too", words.getText());
	}

	/** A click with the window open brings that one to the front; closed, by its button or its corner, the next click opens another. */
	@Test
	public void theWindowIsOnlyOne() throws Exception
	{
		Assume.assumeFalse(GraphicsEnvironment.isHeadless());
		SwingUtilities.invokeAndWait(() ->
		{
			JDialog first = ReportWindow.window(null, null, "", null);
			assertSame(first, ReportWindow.window(null, null, "", null));
			assertEquals("its corner closes it, not hides it", WindowConstants.DISPOSE_ON_CLOSE, first.getDefaultCloseOperation());
			find(first.getContentPane(), JButton.class, "Close").doClick(0);
			JDialog second = ReportWindow.window(null, null, "", null);
			assertNotSame(first, second);
			second.dispose();
		});
	}

	/** With nothing unsent in it, the open window goes on to the fight of now; with words in it, or on their way, it stays as it is. */
	@Test
	public void theOpenWindowTellsOfTheFightOfNow() throws Exception
	{
		Assume.assumeFalse(GraphicsEnvironment.isHeadless());
		final Callback[] asked = new Callback[1];
		OkHttpClient http = new OkHttpClient()
		{
			@Override
			public Call newCall(okhttp3.Request request)
			{
				return (Call) Proxy.newProxyInstance(Call.class.getClassLoader(), new Class<?>[]{Call.class}, (p, m, a) ->
				{
					if (m.getName().equals("enqueue"))
					{
						asked[0] = (Callback) a[0];
					}
					return null;
				});
			}
		};
		final JDialog[] window = new JDialog[1];
		SwingUtilities.invokeAndWait(() ->
		{
			window[0] = ReportWindow.window(null, null, "Monster: Kraken\n", http);
			assertSame(window[0], ReportWindow.window(null, null, "Monster: Zulrah\n", http));
			assertTrue("nothing written yet", goesWithIt(window[0]).contains("Monster: Zulrah"));
			find(window[0].getContentPane(), JTextArea.class, null).setText("it is wrong");
			ReportWindow.window(null, null, "Monster: Vorkath\n", http);
			assertTrue("written about the other", goesWithIt(window[0]).contains("Monster: Zulrah"));
			assertEquals("it is wrong", find(window[0].getContentPane(), JTextArea.class, null).getText());
			find(window[0].getContentPane(), JButton.class, "Send the report").doClick(0);
			find(window[0].getContentPane(), JTextArea.class, null).setText("");
			ReportWindow.window(null, null, "Monster: Vorkath\n", http);
			assertTrue("on its way", goesWithIt(window[0]).contains("Monster: Zulrah"));
			find(window[0].getContentPane(), JTextArea.class, null).setText("it is wrong");
		});
		asked[0].onResponse(null, new okhttp3.Response.Builder().code(200).message("OK").protocol(okhttp3.Protocol.HTTP_1_1)
			.request(new okhttp3.Request.Builder().url("http://localhost/").build()).body(okhttp3.ResponseBody.create(null, "")).build());
		SwingUtilities.invokeAndWait(() -> { });
		SwingUtilities.invokeAndWait(() ->
		{
			ReportWindow.window(null, null, "Monster: Vorkath\n", http);
			assertTrue("that one is sent", goesWithIt(window[0]).contains("Monster: Vorkath"));
			assertEquals("", find(window[0].getContentPane(), JTextArea.class, null).getText());
			window[0].dispose();
		});
	}

	/** What the window says goes with the words: its text that cannot be written in. */
	private static String goesWithIt(java.awt.Container in)
	{
		StringBuilder out = new StringBuilder();
		for (java.awt.Component c : in.getComponents())
		{
			if (c instanceof JTextArea && !((JTextArea) c).isEditable())
			{
				out.append(((JTextArea) c).getText());
			}
			else if (c instanceof java.awt.Container)
			{
				out.append(goesWithIt((java.awt.Container) c));
			}
		}
		return out.toString();
	}

	@Test
	public void theLastMonsterIsSaidToBeTheLastOne()
	{
		Client client = (Client) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{Client.class}, (p, m, a) -> null);
		ReportWindow.Monster kraken = new ReportWindow.Monster("Kraken", 494);
		assertTrue(ReportWindow.context(client, kraken, true).startsWith("Monster: Kraken (id 494)\n"));
		assertTrue(ReportWindow.context(client, kraken, false).startsWith("Monster: Kraken (id 494), the last one fought\n"));
		assertTrue(ReportWindow.context(client, null, false).startsWith("Monster: none\n"));
	}

	@Test
	public void theWindowOpensOnAClickAndNotWithAProfile() throws Exception
	{
		ConfigChanged change = new ConfigChanged();
		change.setGroup("boltswapreminder");
		change.setKey("reportBug");
		change.setOldValue("false");
		change.setNewValue("true");
		// another profile loaded, by hand or on login: RuneLite tells it from its executor
		assertFalse(ReportWindow.clicked(change, "boltswapreminder"));
		// the default written into a profile that had none
		change.setOldValue(null);
		change.setNewValue("false");
		assertFalse(ReportWindow.clicked(change, "boltswapreminder"));
		// a click in the settings, whichever way the box goes
		final boolean[] clicked = new boolean[2];
		SwingUtilities.invokeAndWait(() ->
		{
			change.setOldValue("false");
			change.setNewValue("true");
			clicked[0] = ReportWindow.clicked(change, "boltswapreminder");
			change.setOldValue("true");
			change.setNewValue("false");
			clicked[1] = ReportWindow.clicked(change, "boltswapreminder");
		});
		assertTrue(clicked[0]);
		assertTrue(clicked[1]);
		change.setKey("overlay");
		SwingUtilities.invokeAndWait(() -> clicked[0] = ReportWindow.clicked(change, "boltswapreminder"));
		assertFalse(clicked[0]);
	}

	/** Counts the window instead of showing it. */
	private static final class Counting extends BoltSwapReminderPlugin
	{
		private int shown;

		@Override
		void showReport(String monster, String context)
		{
			shown++;
		}
	}

	private static ConfigChanged change(String from, String to)
	{
		ConfigChanged change = new ConfigChanged();
		change.setGroup("boltswapreminder");
		change.setKey("reportBug");
		change.setOldValue(from);
		change.setNewValue(to);
		return change;
	}

	/** From the settings to the window, on the plugin itself: a click opens it; the settings' "Reset" and a profile do not. */
	@Test
	public void onlyAClickReachesTheWindow() throws Exception
	{
		Counting plugin = new Counting();
		set(plugin, "client", Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{Client.class}, (p, m, a) -> null));
		set(plugin, "clientThread", new ClientThread()
		{
			@Override
			public void invokeLater(Runnable r)
			{
				r.run();
			}
		});
		SwingUtilities.invokeAndWait(() -> plugin.onConfigChanged(change("false", "true")));
		SwingUtilities.invokeAndWait(() -> { });
		assertEquals("a click", 1, plugin.shown);
		// RuneLite puts every setting back, tells of each one, and then calls resetConfiguration
		SwingUtilities.invokeAndWait(() ->
		{
			plugin.onConfigChanged(change("true", "false"));
			plugin.resetConfiguration();
		});
		SwingUtilities.invokeAndWait(() -> { });
		assertEquals("the settings' Reset", 1, plugin.shown);
		// a right click on the one setting, Reset: taken out, then its default written
		SwingUtilities.invokeAndWait(() ->
		{
			plugin.onConfigChanged(change("true", null));
			plugin.onConfigChanged(change(null, "false"));
		});
		SwingUtilities.invokeAndWait(() -> { });
		assertEquals("the setting's Reset", 1, plugin.shown);
		plugin.onConfigChanged(change("false", "true"));
		SwingUtilities.invokeAndWait(() -> { });
		assertEquals("a profile", 1, plugin.shown);
		SwingUtilities.invokeAndWait(() -> plugin.onConfigChanged(change("true", "false")));
		SwingUtilities.invokeAndWait(() -> { });
		assertEquals("another click", 2, plugin.shown);
		SwingUtilities.invokeAndWait(() ->
		{
			plugin.onConfigChanged(change("false", "true"));
			plugin.onConfigChanged(change("true", "false"));
		});
		SwingUtilities.invokeAndWait(() -> { });
		assertEquals("two clicks before the window shows", 3, plugin.shown);
	}

	private static void set(BoltSwapReminderPlugin plugin, String field, Object value) throws ReflectiveOperationException
	{
		Field f = BoltSwapReminderPlugin.class.getDeclaredField(field);
		f.setAccessible(true);
		f.set(plugin, value);
	}
}
