package org.mediaplayer.server;

import org.mediaplayer.core.DataPlaylistEntry;
import org.mediaplayer.core.Playlist;
import org.mediaplayer.core.Session;
import org.mediaplayer.core.TrackEntry;
import org.mediaplayer.core.Generics.GenericAudio;
import org.mediaplayer.core.Generics.GenericUI;
import org.mediaplayer.core.connection.MediaPlayerClient;
import org.mediaplayer.desktop.DesktopFileLogic;

import Tools.Core.Files.DataMultiSystem;
import Tools.Core.Files.Data.DataTypes.DataBoolean;
import Tools.Core.Files.Data.DataTypes.DataDate;
import Tools.Core.Files.Data.DataTypes.DataInt;
import Tools.Core.Files.Data.DataTypes.DataString;
import Tools.Core.Files.Generics.GenericFileManager;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutionException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class ServerTest {
	ServerMock server;
	MediaPlayerClient client;
	
	ClientMock desktopClient;
	
	ServerFileLogic serverFileLogic;
	DesktopFileLogic clientFileLogic;
	
	MediaPlayerClient client2;
	DesktopFileLogic client2FileLogic;
	ClientMock desktopClient2;
	@BeforeEach
	public void setup() {
		createMockServer();
		createMockClient();
		createSoundtracks();
	}
	public void createMockServer() {
		try {
			serverFileLogic = new ServerFileLogicMock();
			serverFileLogic.create();
			server = new ServerMock();
			server.create(serverFileLogic);
		} catch (Exception e) {
			e.printStackTrace();
		}
	}
	public void createMockClient() {
		try {
			clientFileLogic = new ClientFileLogicMock();
			clientFileLogic.create();
			
			GenericAudio audio = new ClientAudioMock();
			GenericUI ui = new ClientUiMock();
			GenericFileManager fileManager = new FileManagerMock();
			
			client = new MediaPlayerClient(fileManager);
			desktopClient = new ClientMock(new ThreadsystemMock(), client);
			
			client.create(clientFileLogic, audio, ui, desktopClient);
			
			server.addConnection(desktopClient, (t) -> {
				System.out.println("###Client###");
				System.out.println("Write: " + t);
			});
		} catch (Exception e) {
			e.printStackTrace();
		}
	}
	public void createMockClient2() {
		try {
			client2FileLogic = new ClientFileLogicMock();
			client2FileLogic.create();
			
			GenericAudio audio = new ClientAudioMock();
			GenericUI ui = new ClientUiMock();
			GenericFileManager fileManager = new FileManagerMock();
			
			client2 = new MediaPlayerClient(fileManager);
			desktopClient2 = new ClientMock(new ThreadsystemMock(), client2);
			
			client2.create(client2FileLogic, audio, ui, desktopClient2);
			
			server.addConnection(desktopClient2, (t) -> {
				System.out.println("###Client 2###");
				System.out.println("Write: " + t);
			});
		} catch (Exception e) {
			e.printStackTrace();
		}
	}
	public void createSoundtracks() {
		for(int i = 0; i < 100; i++) {
			UUID id = UUID.randomUUID();
			clientFileLogic.getSoundtracks().getItems().put(id.toString(), createRandomEntry("entry" + i, id));
			serverFileLogic.getSoundtracks().getItems().put(id.toString(), createRandomEntry("entry" + i, id));
		}
	}
	
	//Full-Sync-Tests
	@Test
	public void fullSyncRequestZeroChangesWithSoundtracksTest() throws ExecutionException, InterruptedException {
		Map<String, TrackEntry> before = new HashMap<>(clientFileLogic.getSoundtracks().getItems());
		client.requestSync();
		Map<String, TrackEntry> after = clientFileLogic.getSoundtracks().getItems();
		assertEquals(before.size(), after.size());
		before.forEach((id, entry) -> {
			assertTrue(after.containsKey(id));
			TrackEntry other = after.get(id);
			assertEquals(entry, other);
		});
		assertEquals(before, after);
	}
	@Test
	public void fullSyncRequestWithChangesTest() throws ExecutionException, InterruptedException {
		Map<String, TrackEntry> serverMap = serverFileLogic.getSoundtracks().getItems();
		
		TrackEntry randomEntry = createRandomEntry("change", UUID.randomUUID());
		serverMap.put(randomEntry.id, randomEntry);
		
		Map<String, TrackEntry> beforeMap = new HashMap<>(clientFileLogic.getSoundtracks().getItems());
		client.requestSync();
		Map<String, TrackEntry> clientMap = new HashMap<>(clientFileLogic.getSoundtracks().getItems());
		assertNotEquals(beforeMap, clientMap);
		/**
		assertEquals(serverMap.size(), clientMap.size());
		serverMap.forEach((id, entry) -> {
			assertTrue(clientMap.containsKey(id));
			TrackEntry other = clientMap.get(id);
			assertFalse(other == entry);
			assertEquals(entry, other);
		});**/
		assertEquals(clientMap, serverMap);
	}
	@Test
	public void fullSyncRequestWithDeleteEntryTest() throws ExecutionException, InterruptedException {
		Map<String, TrackEntry> serverMap = serverFileLogic.getSoundtracks().getItems();
		
		String deleteId = serverMap.keySet().iterator().next();
		serverMap.remove(deleteId);
		
		Map<String, TrackEntry> beforeMap = new HashMap<>(clientFileLogic.getSoundtracks().getItems());
		assertTrue(beforeMap.containsKey(deleteId));
		
		client.requestSync();
		Map<String, TrackEntry> clientMap = clientFileLogic.getSoundtracks().getItems();
		assertNotEquals(beforeMap, clientMap);
		
		assertFalse(clientMap.containsKey(deleteId));
		assertFalse(serverMap.containsKey(deleteId));
		/**
		assertEquals(serverMap.size(), clientMap.size());
		serverMap.forEach((id, entry) -> {
			assertTrue(clientMap.containsKey(id));
			TrackEntry other = clientMap.get(id);
			assertFalse(other == entry);
			assertEquals(entry, other);
		});**/
		assertEquals(clientMap, serverMap);
	}
	@Test
	public void fullSyncRequestWithPlaylistTest() throws ExecutionException, InterruptedException {
		Map<String, Playlist> beforeMap =  new HashMap<>(clientFileLogic.getPlaylists().getItems());
		Map<String, Playlist> serverMap = serverFileLogic.getPlaylists().getItems();
		
		String id = UUID.randomUUID().toString();
		Playlist playlist = new Playlist(Path.of("Playlists/playlist.mp3"), createFirstPlaylist(5).stream().map((eId) -> new DataPlaylistEntry(new DataString(eId))).toList(), List.of(), id);
		serverMap.put(id, playlist);
		
		assertNotEquals(beforeMap, serverMap);
		
		client.requestSync();
		Map<String, Playlist> clientMap = clientFileLogic.getPlaylists().getItems();
		assertNotEquals(beforeMap, clientMap);
		assertEquals(clientMap, serverMap);
	}
	@Test
	public void fullSyncRequestWithDeletePlaylistTest() throws ExecutionException, InterruptedException {
		Map<String, Playlist> serverMap = serverFileLogic.getPlaylists().getItems();
		
		String id = UUID.randomUUID().toString();
		Playlist playlist = new Playlist(Path.of("Playlists/playlist.mp3"), createFirstPlaylist(5).stream().map((eId) -> new DataPlaylistEntry(new DataString(eId))).toList(), List.of(), id);
		serverMap.put(id, playlist);
		
		client.requestSync();
		Map<String, Playlist> clientMap = clientFileLogic.getPlaylists().getItems();
		assertEquals(serverMap, clientMap);
		
		serverMap.remove(id);
		
		Map<String, Playlist> beforeMap = new HashMap<>(clientFileLogic.getPlaylists().getItems());
		assertTrue(beforeMap.containsKey(id));
		
		client.requestSync();
		assertNotEquals(beforeMap, clientMap);
		
		assertFalse(clientMap.containsKey(id));
		assertFalse(serverMap.containsKey(id));
		
		assertEquals(clientMap, serverMap);
	}
	@Test
	public void fullSyncRequestWithSessionTest() throws ExecutionException, InterruptedException {
		Map<String, Playlist> beforeMap =  new HashMap<>(clientFileLogic.getSessions().getItems());
		Map<String, Session> serverMap = serverFileLogic.getSessions().getItems();
		
		String sessionId = UUID.randomUUID().toString();
		Session session = new Session(Path.of("Sessions/session.txt"), sessionId, createFirstPlaylist(5).stream().map((eId) -> new DataPlaylistEntry(new DataString(eId))).toList(), 
				new DataInt(0), new DataBoolean(false), new DataDate(true), new DataDate(true));
		serverMap.put(sessionId, session);
		
		client.requestSync();
		Map<String, Session> clientMap = clientFileLogic.getSessions().getItems();
		assertNotEquals(beforeMap, clientMap);
		assertEquals(clientMap, serverMap);
	}
	@Test
	public void createPlaylistTest() throws IOException {
		List<String> ids = createFirstPlaylist(10);
		
		Map<String, Playlist> clientMap = clientFileLogic.getPlaylists().getItems();
		Map<String, Playlist> serverMap = serverFileLogic.getPlaylists().getItems();
		Playlist playlist = client.createPlaylist(Path.of("Playlists/playlist.txt"), ids, List.of());
		
		assertTrue(clientMap.containsKey(playlist.id));
		assertTrue(serverMap.containsKey(playlist.id));
		
		assertEquals(clientMap, serverMap);
		assertEquals(clientMap.get(playlist.id), serverMap.get(playlist.id));
	}
	@Test
	public void createPlaylistWithSecondClientTest() throws IOException {
		createMockClient2();
		
		List<String> ids = createFirstPlaylist(10);
		Map<String, Playlist> clientMap = clientFileLogic.getPlaylists().getItems();
		Map<String, Playlist> client2Map = client2FileLogic.getPlaylists().getItems();
		Playlist playlist = client.createPlaylist(Path.of("Playlists/playlist.txt"), ids, List.of());
		
		assertTrue(clientMap.containsKey(playlist.id));
		assertTrue(client2Map.containsKey(playlist.id));
		
		assertEquals(clientMap, client2Map);
		assertEquals(clientMap.get(playlist.id), client2Map.get(playlist.id));
	}
	@Test
	public void createPlaylistSyncTest() throws IOException, ExecutionException, InterruptedException {
		List<String> ids = createFirstPlaylist(10);
		Map<String, Playlist> clientMap = clientFileLogic.getPlaylists().getItems();
		
		//so that version isnt 0:
		Playlist earlierPlaylist = client.createPlaylist(Path.of("Playlists/playlist_not_important.txt"), ids, List.of());
		
		Playlist playlist = client.createPlaylist(Path.of("Playlists/playlist.txt"), ids, List.of());
		
		assertEquals(2, server.getServerData().currentVersion());
		
		createMockClient2();
		client2.getClientData().version.set(1);

		Map<String, Playlist> client2MapBefore = new HashMap<>(client2FileLogic.getPlaylists().getItems());
		assertFalse(client2MapBefore.containsKey(playlist.id));
		
		client2.requestSync();
		Map<String, Playlist> client2Map = client2FileLogic.getPlaylists().getItems();
		
		assertNotEquals(client2MapBefore, client2Map);
		assertFalse(client2Map.containsKey(earlierPlaylist.id));
		
		assertTrue(clientMap.containsKey(playlist.id));
		assertTrue(client2Map.containsKey(playlist.id));
		
		assertEquals(1, client2Map.size());
		assertEquals(2, client2.getClientData().version.get());
		assertEquals(2, client.getClientData().version.get());
		
		assertEquals(clientMap.get(playlist.id), client2Map.get(playlist.id));
	}
	
	@Test
	public void renameSoundtrackTest() throws ExecutionException, InterruptedException {
		Map<String, TrackEntry> serverMap = serverFileLogic.getSoundtracks().getItems();
		Map<String, TrackEntry> clientMap = clientFileLogic.getSoundtracks().getItems();
		assertEquals(serverMap, clientMap);
		
		TrackEntry randomEntry = clientMap.values().iterator().next();
		client.renameSoundtrack(randomEntry, Path.of("Soundtracks", "renamed"));
		assertEquals(randomEntry.getName(), "renamed");
		assertEquals(serverMap, clientMap);
		assertEquals(randomEntry.path, serverMap.get(randomEntry.id).path);
	}
	@Test
	public void renamePlaylistTest() throws ExecutionException, InterruptedException, IOException {
		List<String> ids = createFirstPlaylist(10);
		
		Map<String, Playlist> serverMap = serverFileLogic.getPlaylists().getItems();
		Map<String, Playlist> clientMap = clientFileLogic.getPlaylists().getItems();
		assertEquals(serverMap, clientMap);
		
		Playlist playlist = client.createPlaylist(Path.of("Playlists/playlist.txt"), ids, List.of());
		assertTrue(serverMap.containsKey(playlist.id));
		assertEquals(serverMap, clientMap);

		client.renamePlaylist(playlist, Path.of("Playlists", "renamed"));
		assertEquals(playlist.getName(), "renamed");
		assertEquals(serverMap, clientMap);
		assertEquals(playlist.path, serverMap.get(playlist.id).path);
	}
	@Test
	public void renameSessionTest() throws ExecutionException, InterruptedException, IOException {
		List<String> ids = createFirstPlaylist(10);
		
		Map<String, Session> serverMap = serverFileLogic.getSessions().getItems();
		Map<String, Session> clientMap = clientFileLogic.getSessions().getItems();
		assertEquals(serverMap, clientMap);
		
		Session session = client.createSession(Path.of("Sessions/session.txt"), List.of(), ids, true, false);
		assertTrue(serverMap.containsKey(session.id));
		assertEquals(serverMap, clientMap);

		client.renameSession(session, Path.of("Sessions", "renamed"));
		assertEquals(session.getName(), "renamed");
		assertEquals(serverMap, clientMap);
		assertEquals(session.path, serverMap.get(session.id).path);
	}
	
	@Test
	public void deleteSoundtrackTest() {
		Map<String, TrackEntry> serverMap = serverFileLogic.getSoundtracks().getItems();
		Map<String, TrackEntry> clientMap = clientFileLogic.getSoundtracks().getItems();
		assertEquals(serverMap, clientMap);
		
		TrackEntry randomEntry = clientMap.values().iterator().next();
		client.deleteSoundtrack(randomEntry);
		assertFalse(clientMap.containsKey(randomEntry.id));
		assertEquals(serverMap, clientMap);
	}
	@Test
	public void deletePlaylistTest() throws IOException {
		List<String> ids = createFirstPlaylist(10);
		
		Map<String, Playlist> serverMap = serverFileLogic.getPlaylists().getItems();
		Map<String, Playlist> clientMap = clientFileLogic.getPlaylists().getItems();
		assertEquals(serverMap, clientMap);
		
		Playlist playlist = client.createPlaylist(Path.of("Playlists/playlist.txt"), ids, List.of());
		assertTrue(serverMap.containsKey(playlist.id));
		assertEquals(serverMap, clientMap);

		client.deletePlaylist(playlist);
		assertFalse(clientMap.containsKey(playlist.id));
		assertEquals(serverMap, clientMap);
	}
	@Test
	public void deleteSessionTest() throws IOException {
		List<String> ids = createFirstPlaylist(10);
		
		Map<String, Session> serverMap = serverFileLogic.getSessions().getItems();
		Map<String, Session> clientMap = clientFileLogic.getSessions().getItems();
		assertEquals(serverMap, clientMap);
		
		Session session = client.createSession(Path.of("Sessions/session.txt"), List.of(), ids, true, false);
		assertTrue(serverMap.containsKey(session.id));
		assertEquals(serverMap, clientMap);

		client.deleteSession(session);
		assertFalse(clientMap.containsKey(session.id));
		assertEquals(serverMap, clientMap);
	}
	@Test
	public void addSoundtrackToTest() throws IOException {
		Map<String, Playlist> serverPlaylistMap = serverFileLogic.getPlaylists().getItems();
		Map<String, Playlist> clientPlaylistMap = clientFileLogic.getPlaylists().getItems();
		assertEquals(serverPlaylistMap, clientPlaylistMap);
		
		Playlist playlist = client.createPlaylist(Path.of("Playlists/playlist.txt"), List.of(), List.of());
		assertTrue(serverPlaylistMap.containsKey(playlist.id));
		assertEquals(serverPlaylistMap, clientPlaylistMap);

		Map<String, TrackEntry> clientSoundtracksMap = clientFileLogic.getSoundtracks().getItems();
		TrackEntry randomEntry = clientSoundtracksMap.values().iterator().next();
		client.addSoundtrackToPlaylist(new DataPlaylistEntry(new DataString(randomEntry.id)), playlist);
		assertEquals(1, playlist.size());
		assertEquals(clientPlaylistMap, serverPlaylistMap);
		assertEquals(playlist.get(), serverPlaylistMap.get(playlist.id).get());
	}
	@Test
	public void addSoundtrackToOutdatedPlaylistTest() throws IOException, ExecutionException, InterruptedException {
		List<String> ids = createFirstPlaylist(2);
		Map<String, Playlist> serverPlaylistMap = serverFileLogic.getPlaylists().getItems();
		Map<String, Playlist> clientPlaylistMap = clientFileLogic.getPlaylists().getItems();
		assertEquals(serverPlaylistMap, clientPlaylistMap);
		
		//Create empty playlist
		Playlist playlist = client.createPlaylist(Path.of("Playlists/playlist.txt"), List.of(), List.of());
		assertTrue(serverPlaylistMap.containsKey(playlist.id));
		assertEquals(serverPlaylistMap, clientPlaylistMap);
		
		//Create second client and sync
		createMockClient2();
		client2.requestSync();
		Map<String, Playlist> client2PlaylistMap = client2FileLogic.getPlaylists().getItems();
		Playlist client2Playlist = client2PlaylistMap.get(playlist.id);
		assertEquals(playlist.get(), client2Playlist.get());
		
		//Disconnect second client and add first track to playlist of client
		desktopClient2.setOnline(false);

		client.addSoundtrackToPlaylist(new DataPlaylistEntry(new DataString(ids.get(0))), playlist);
		assertEquals(1, playlist.size());
		assertEquals(playlist.get(), serverPlaylistMap.get(playlist.id).get());
		
		assertNotEquals(playlist.get(), client2Playlist.get());
		
		//Reconnect second client and add second track to playlist of second client
		desktopClient2.setOnline(true);
		
		client2.addSoundtrackToPlaylist(new DataPlaylistEntry(new DataString(ids.get(1))), client2Playlist);
		
		//TODO Check if sync event was created
		assertEquals(playlist.get(), client2Playlist.get());
		assertEquals(playlist.size(), 2);
	}
	@Test
	public void removeSoundtrackFromTest() throws IOException {
		Map<String, Playlist> serverPlaylistMap = serverFileLogic.getPlaylists().getItems();
		Map<String, Playlist> clientPlaylistMap = clientFileLogic.getPlaylists().getItems();
		assertEquals(serverPlaylistMap, clientPlaylistMap);
		
		List<String> ids = createFirstPlaylist(10);
		Playlist playlist = client.createPlaylist(Path.of("Playlists/playlist.txt"), ids, List.of());
		assertTrue(serverPlaylistMap.containsKey(playlist.id));
		assertEquals(serverPlaylistMap, clientPlaylistMap);
		assertEquals(playlist.get(), serverPlaylistMap.get(playlist.id).get());

		DataPlaylistEntry dpe = playlist.get(0);
		client.removeSoundtrackFrom(dpe.id.get(), playlist);
		assertEquals(9, playlist.size());
		assertEquals(clientPlaylistMap, serverPlaylistMap);
		assertEquals(9, serverPlaylistMap.get(playlist.id).size());
	}
	@Test
	public void linkEntryToTest() throws IOException {
		Map<String, Playlist> serverPlaylistMap = serverFileLogic.getPlaylists().getItems();
		Map<String, Playlist> clientPlaylistMap = clientFileLogic.getPlaylists().getItems();
		assertEquals(serverPlaylistMap, clientPlaylistMap);
		
		List<String> ids = createFirstPlaylist(10);
		Playlist playlist = client.createPlaylist(Path.of("Playlists/playlist.txt"), ids, List.of());
		assertTrue(serverPlaylistMap.containsKey(playlist.id));
		assertEquals(serverPlaylistMap, clientPlaylistMap);
		assertEquals(playlist.get(), serverPlaylistMap.get(playlist.id).get());

		DataPlaylistEntry dpe = playlist.get(0);
		DataPlaylistEntry next = playlist.get(1);
		client.linkEntryTo(playlist, dpe, next.id);
		
		assertEquals(clientPlaylistMap, serverPlaylistMap);
		assertEquals(dpe.getForcedNext(), next.id.get());
		DataPlaylistEntry serverDpe = serverPlaylistMap.get(playlist.id).get(0);
		assertEquals(dpe, serverDpe);
		//Unnecessary
		assertEquals(serverDpe.getForcedNext(), next.id.get());
	}
	@Test
	public void addSubplaylistTest() throws IOException {
		Map<String, Playlist> serverPlaylistMap = serverFileLogic.getPlaylists().getItems();
		Map<String, Playlist> clientPlaylistMap = clientFileLogic.getPlaylists().getItems();
		assertEquals(serverPlaylistMap, clientPlaylistMap);
		
		List<String> ids = createFirstPlaylist(15);
		Playlist playlist = client.createPlaylist(Path.of("Playlists/playlist.txt"), ids.subList(0, 5), List.of());
		assertTrue(serverPlaylistMap.containsKey(playlist.id));
		assertEquals(serverPlaylistMap, clientPlaylistMap);
		assertEquals(playlist.get(), serverPlaylistMap.get(playlist.id).get());
		
		Playlist subplaylist = client.createPlaylist(Path.of("Playlists/playlist1.txt"), ids.subList(5, 10), List.of());
		assertTrue(serverPlaylistMap.containsKey(subplaylist.id));
		assertEquals(serverPlaylistMap, clientPlaylistMap);
		assertEquals(subplaylist.get(), serverPlaylistMap.get(subplaylist.id).get());

		client.addSubplaylist(playlist, subplaylist.id);
		assertEquals(clientPlaylistMap, serverPlaylistMap);
		assertEquals(1, playlist.getSubPlaylists().size());
		assertTrue(playlist.getSubPlaylists().contains(new DataString(subplaylist.id)));
		assertEquals(playlist.getSubPlaylists(), serverPlaylistMap.get(playlist.id).getSubPlaylists());
	}
	@Test
	public void addSubplaylistWithOutdatedSubplaylistsTest() throws IOException, ExecutionException, InterruptedException {
		Map<String, Playlist> serverPlaylistMap = serverFileLogic.getPlaylists().getItems();
		Map<String, Playlist> clientPlaylistMap = clientFileLogic.getPlaylists().getItems();
		assertEquals(serverPlaylistMap, clientPlaylistMap);
		
		List<String> ids = createFirstPlaylist(15);
		
		//Create playlist
		Playlist playlist = client.createPlaylist(Path.of("Playlists/playlist.txt"), ids.subList(0, 5), List.of());
		assertTrue(serverPlaylistMap.containsKey(playlist.id));
		assertEquals(serverPlaylistMap, clientPlaylistMap);
		assertEquals(playlist.get(), serverPlaylistMap.get(playlist.id).get());
		
		//Create two subplaylists
		Playlist subplaylist1 = client.createPlaylist(Path.of("Playlists/playlist1.txt"), ids.subList(5, 10), List.of());
		assertTrue(serverPlaylistMap.containsKey(subplaylist1.id));
		assertEquals(serverPlaylistMap, clientPlaylistMap);
		assertEquals(subplaylist1.get(), serverPlaylistMap.get(subplaylist1.id).get());
		
		Playlist subplaylist2 = client.createPlaylist(Path.of("Playlists/playlist2.txt"), ids.subList(5, 10), List.of());
		assertTrue(serverPlaylistMap.containsKey(subplaylist2.id));
		assertEquals(serverPlaylistMap, clientPlaylistMap);
		assertEquals(subplaylist2.get(), serverPlaylistMap.get(subplaylist2.id).get());
		
		//Create second client and sync
		createMockClient2();
		client2.requestSync();
		Map<String, Playlist> client2PlaylistMap = client2FileLogic.getPlaylists().getItems();
		Playlist client2Playlist = client2PlaylistMap.get(playlist.id);
		assertEquals(playlist.get(), client2Playlist.get());
		
		//disconnect second client and add first subplaylist
		desktopClient2.setOnline(false);
		
		client.addSubplaylist(playlist, subplaylist1.id);
		assertEquals(clientPlaylistMap, serverPlaylistMap);
		assertEquals(1, playlist.getSubPlaylists().size());
		assertTrue(playlist.getSubPlaylists().contains(new DataString(subplaylist1.id)));
		assertEquals(playlist.getSubPlaylists(), serverPlaylistMap.get(playlist.id).getSubPlaylists());
		
		assertNotEquals(playlist.getSubPlaylists(), client2Playlist.getSubPlaylists());
		
		//reconnect second client and add second subplaylist
		desktopClient2.setOnline(true);
		client2.addSubplaylist(client2Playlist, subplaylist2.id);
		assertEquals(playlist.getSubPlaylists(), client2Playlist.getSubPlaylists());
		assertEquals(2, playlist.getSubPlaylists().size());
		//TODO check for sync event
	}
	@Test
	public void removeSubplaylistTest() throws IOException {
		Map<String, Playlist> serverPlaylistMap = serverFileLogic.getPlaylists().getItems();
		Map<String, Playlist> clientPlaylistMap = clientFileLogic.getPlaylists().getItems();
		assertEquals(serverPlaylistMap, clientPlaylistMap);
		
		List<String> ids = createFirstPlaylist(10);
		
		Playlist subplaylist = client.createPlaylist(Path.of("Playlists/playlist.txt"), ids.subList(5, 10), List.of());
		assertTrue(serverPlaylistMap.containsKey(subplaylist.id));
		assertEquals(serverPlaylistMap, clientPlaylistMap);
		assertEquals(subplaylist.get(), serverPlaylistMap.get(subplaylist.id).get());
		
		Playlist playlist = client.createPlaylist(Path.of("Playlists/playlist1.txt"), ids.subList(0, 5), List.of(subplaylist.id));
		assertTrue(serverPlaylistMap.containsKey(playlist.id));
		assertEquals(serverPlaylistMap, clientPlaylistMap);
		assertEquals(playlist.get(), serverPlaylistMap.get(playlist.id).get());
		
		assertEquals(1, playlist.getSubPlaylists().size());
		assertTrue(playlist.getSubPlaylists().contains(new DataString(subplaylist.id)));
		assertEquals(playlist.getSubPlaylists(), serverPlaylistMap.get(playlist.id).getSubPlaylists());

		client.removeSubplaylist(playlist, subplaylist.id);
		assertEquals(clientPlaylistMap, serverPlaylistMap);
		assertEquals(0, playlist.getSubPlaylists().size());
		assertEquals(0, serverPlaylistMap.get(playlist.id).getSubPlaylists().size());
	}
	@Test
	public void removeSubplaylistWith2SubplaylistsTest() throws IOException {
		Map<String, Playlist> serverPlaylistMap = serverFileLogic.getPlaylists().getItems();
		Map<String, Playlist> clientPlaylistMap = clientFileLogic.getPlaylists().getItems();
		assertEquals(serverPlaylistMap, clientPlaylistMap);
		
		List<String> ids = createFirstPlaylist(15);
		
		Playlist subplaylist1 = client.createPlaylist(Path.of("Playlists/playlist.txt1"), ids.subList(5, 10), List.of());
		assertTrue(serverPlaylistMap.containsKey(subplaylist1.id));
		assertEquals(serverPlaylistMap, clientPlaylistMap);
		assertEquals(subplaylist1.get(), serverPlaylistMap.get(subplaylist1.id).get());
		
		Playlist subplaylist2 = client.createPlaylist(Path.of("Playlists/playlist.txt2"), ids.subList(10, 15), List.of());
		assertTrue(serverPlaylistMap.containsKey(subplaylist2.id));
		assertEquals(serverPlaylistMap, clientPlaylistMap);
		assertEquals(subplaylist2.get(), serverPlaylistMap.get(subplaylist2.id).get());
		
		Playlist playlist = client.createPlaylist(Path.of("Playlists/playlist.txt"), ids.subList(0, 5), List.of(subplaylist1.id, subplaylist2.id));
		assertTrue(serverPlaylistMap.containsKey(playlist.id));
		assertEquals(serverPlaylistMap, clientPlaylistMap);
		assertEquals(playlist.get(), serverPlaylistMap.get(playlist.id).get());
		
		assertEquals(2, playlist.getSubPlaylists().size());
		assertTrue(playlist.getSubPlaylists().contains(new DataString(subplaylist1.id)));
		assertTrue(playlist.getSubPlaylists().contains(new DataString(subplaylist2.id)));
		assertEquals(playlist.getSubPlaylists(), serverPlaylistMap.get(playlist.id).getSubPlaylists());

		client.removeSubplaylist(playlist, subplaylist1.id);
		assertEquals(clientPlaylistMap, serverPlaylistMap);
		assertEquals(1, playlist.getSubPlaylists().size());
		assertTrue(playlist.getSubPlaylists().contains(new DataString(subplaylist2.id)));
		assertEquals(playlist.getSubPlaylists(), serverPlaylistMap.get(playlist.id).getSubPlaylists());
	}
	@Test
	public void shuffleSessionTest() throws IOException {
		List<String> ids = createFirstPlaylist(10);
		
		Map<String, Session> serverMap = serverFileLogic.getSessions().getItems();
		Map<String, Session> clientMap = clientFileLogic.getSessions().getItems();
		assertEquals(serverMap, clientMap);
		
		Session session = client.createSession(Path.of("Sessions/session.txt"), List.of(), ids, true, false);
		List<DataPlaylistEntry> entriesSnapshot = new ArrayList<>(session.get());
		assertTrue(serverMap.containsKey(session.id));
		assertEquals(serverMap, clientMap);

		client.shuffle(session, false);
		assertNotEquals(entriesSnapshot, session.get());
		assertEquals(serverMap, clientMap);
		//TODO: Check if no sync was thrown
	}
	@Test
	public void shuffleOutdatedSessionTest() throws IOException, ExecutionException, InterruptedException {
		List<String> ids = createFirstPlaylist(10);
		
		Map<String, Session> serverMap = serverFileLogic.getSessions().getItems();
		Map<String, Session> clientMap = clientFileLogic.getSessions().getItems();
		assertEquals(serverMap, clientMap);
		
		//Create session with 9 entries
		Session session = client.createSession(Path.of("Sessions/session.txt"), List.of(), ids.subList(0, 9), true, false);
		assertTrue(serverMap.containsKey(session.id));
		assertEquals(serverMap, clientMap);
		
		//Create second client and get the its session
		createMockClient2();
		client2.requestSync();
		Map<String, Session> client2Map = client2FileLogic.getSessions().getItems();
		Session client2Session = client2Map.get(session.id);
		assertEquals(session.get(), client2Session.get());
		
		//Disconnect second client and modify session
		desktopClient2.setOnline(false);
		client.addSoundtrackToSession(new DataPlaylistEntry(new DataString(ids.get(9))), session);
		
		assertNotEquals(session.get(), client2Session.get());
		assertEquals(10, session.size());
		assertEquals(9, client2Session.size());
		
		//Reconnect second client and trigger sync through invalid shuffle
		desktopClient2.setOnline(true);
		
		//Shuffle created sync
		client2.shuffle(client2Session, false);
		assertEquals(session.get(), client2Session.get());
		assertEquals(10, client2Session.size());
		//TODO: Check Events for sync
	}
	
	
	
	private TrackEntry createRandomEntry(String name, UUID id)  {
		TrackEntry ret = new TrackEntry(Path.of("Soundtracks", name + ".mp3"), new DataString(), new DataInt(), id.toString());
		ret.dataSystem = new DataMultiSystem<TrackEntry>(new FileManagerMock(), () -> new TrackEntry(Path.of(""), ""));
		return ret;
	}
	private List<String> createFirstPlaylist(int length) {
		List<String> ret = new ArrayList<>();
		int i = 0;
		for(String id: clientFileLogic.getSoundtracks().getItems().keySet())  {
			if(i++ >= length) return ret;
			ret.add(id);
		}
		return ret;
	}
}
