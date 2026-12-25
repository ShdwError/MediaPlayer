package org.mediaplayer.core.connection;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutionException;

import org.mediaplayer.core.DataPlaylistEntry;
import org.mediaplayer.core.Playlist;
import org.mediaplayer.core.Session;
import org.mediaplayer.core.TrackEntry;
import org.mediaplayer.core.Generics.*;
import org.mediaplayer.core.Interfaces.ClientConnectionManager;
import org.mediaplayer.core.connection.dtos.*;
import org.mediaplayer.core.connection.messages.*;
import org.mediaplayer.core.connection.messages.actions.*;
import org.mediaplayer.core.connection.messages.requests.*;

import Tools.Core.Connection.Connactable;
import Tools.Core.Files.DataMultiSystem;
import Tools.Core.Files.FileManager;
import Tools.Core.Files.Data.DataTypes.DataInt;
import Tools.Core.Files.Data.DataTypes.DataString;
import Tools.Core.Files.Data.Exceptions.DataTypeException;
import Tools.Core.Files.Generics.GenericFileManager;

public class MediaPlayerClient implements ClientConnectionManager {
	protected GenericFileLogic fileLogic;
	protected GenericAudio audio;
	protected GenericUI ui;
	
	private DataMultiSystem<ClientData> dataSystem;
	private ClientData clientData;
	
	private ActionManager actionManager;
	private Connactable client;
	
	public MediaPlayerClient(Path path) throws IOException, DataTypeException {
		this(new FileManager(path));
	}
	public MediaPlayerClient(GenericFileManager fileManager) throws IOException, DataTypeException {
		this.dataSystem = new DataMultiSystem<>(fileManager, ClientData::new);
		dataSystem.read();
		clientData = dataSystem.getOrCreate();
	}
	public void create(GenericFileLogic fileLogic, GenericAudio audio, GenericUI ui, Connactable client) {
		this.fileLogic = fileLogic;
		this.audio = audio;
		this.ui = ui;
		this.actionManager = new ActionManager(fileLogic, false);
		this.client = client;
	}
	@Override
	public void followInstruction(String request) {
		Message message = new Message();
		try {
			message.setData(request);
			switch(message.getType()) {
			case "change": runChange((Change) message.get()); break;
			case "sync": applySync((Sync) message.get()); break;
			}
		}
		catch(DataTypeException e) {
			e.printStackTrace();
			//TODO Error
		}
	}
	public void runChange(Change change) {
		//TODO Events
		for(Action actionData: change.getActions()) {
			ActionResult result = actionManager.runAction(actionData, Set.of(), Set.of());
			//TODO UI Events
			if(result == ActionResult.REJECTED) {
				System.out.println("Could not apply action " + actionData);
				try {
					requestFullSync();
				} catch (ExecutionException | InterruptedException e) {
					//TODO Error
				}
				return;
				//TODO Error
			}
		}
		System.out.println("Set Version: " + change.getVersion());
		clientData.version.set(change.getVersion());
	}
	public void applySync(Sync sync) {
		if(sync.isEmpty()) {
			System.out.println("Set Version: " + sync.getVersion());
			clientData.version.set(sync.getVersion());
			return;
		}
		//TODO Events
		if(sync.isFullSync()) {
			List<TrackEntry> soundtracksToDelete = new ArrayList<>();
			fileLogic.getSoundtracks().forEach((id, entry) -> {
				if(!sync.getSoundtracks().containsKey(new DataString(id)))
					soundtracksToDelete.add(entry);
			});
			List<Playlist> playlistsToDelete = new ArrayList<>();
			fileLogic.getPlaylists().forEach((id, playlist) -> {
				if(!sync.getPlaylists().containsKey(new DataString(id)))
					playlistsToDelete.add(playlist);
			});
			List<Session> sessionsToDelete = new ArrayList<>();
			fileLogic.getSessions().forEach((id, session) -> {
				if(!sync.getSessions().containsKey(new DataString(id)))
					sessionsToDelete.add(session);
			});
			
			for(TrackEntry entry: soundtracksToDelete) {
				fileLogic.deleteSoundtrack(entry);
			}
			for(Playlist playlist: playlistsToDelete) {
				fileLogic.deletePlaylist(playlist);
			}
			for(Session session: sessionsToDelete) {
				fileLogic.deleteSession(session);
			}
		}
		sync.getSoundtracks().forEach((id, entryDTO) -> {
			TrackEntry entry = toEntry(id.get(), entryDTO);
			fileLogic.addSoundtrack(entry);
		});
		sync.getPlaylists().forEach((id, playlistDTO) -> {
			Playlist playlist = fileLogic.getPlaylist(id.get());
			if(playlist != null) {
				fileLogic.removeFromInPlaylists(playlist);
				
				playlist.path = playlistDTO.getPath();
				playlist.set(playlistDTO.getPlaylist());
				playlist.setSubplaylists(playlistDTO.getSubplaylists());
				
				fileLogic.addInPlaylists(playlist);
			}
			else {
				playlist = toPlaylist(id.get(), playlistDTO);
				try {
					fileLogic.addPlaylist(playlist);
				} catch (IOException e) {
					//TODO Error
					e.printStackTrace();
				}
			}
		});
		sync.getSessions().forEach((id, sessionDTO) -> {
			Session session = fileLogic.getSession(id.get());
			if(session != null) {
				session.path = sessionDTO.getPath();
				session.set(sessionDTO.getPlaylist());
				session.moveTo(sessionDTO.getPos().get());
				session.setLoop(sessionDTO.shouldLoop().get());
				session.setLastOpened(sessionDTO.getLastOpened().get());
			}
			else {
				session = toSession(id.get(), sessionDTO);
				try {
					fileLogic.addSession(session);
				} catch (IOException e) {
					e.printStackTrace();
				}
			}
			
		});
		System.out.println("Set Version: " + sync.getVersion());
		clientData.version.set(sync.getVersion());
		audio.reset();
		ui.resetAll();
	}
	@Override
	public String answerRequest(String request) {
		//No requests right now
		return null;
	}
	@Override
	public void connectionCreated() {
		// TODO Auto-generated method stub
	}
	@Override
	public void onDisconnect(int statusCode, String reason) {
		if(client != null)
			client.connect();
	}
	private TrackEntry toEntry(String id, TrackEntryDTO entryDTO) {
		//TODO Make Path only in entries and dont allow Path-Traversal
		return new TrackEntry(entryDTO.getPath(), entryDTO.getDescription(), entryDTO.getLength(), id);
	}
	private Playlist toPlaylist(String id, PlaylistDTO playlistDTO) {
		//TODO Make Path only in playlists and dont allow Path-Traversal
		return new Playlist(playlistDTO.getPath(), playlistDTO.getPlaylist(), playlistDTO.getSubplaylists(), id);
	}
	private Session toSession(String id, SessionDTO sessionDTO) {
		//TODO Make Path only in sessions and dont allow Path-Traversal
		return new Session(sessionDTO.getPath(), id, sessionDTO.getPlaylist(), sessionDTO.getPos(), sessionDTO.shouldLoop(), sessionDTO.getCreatedOn(), sessionDTO.getLastOpened());
	}
	public void requestFullSync() throws ExecutionException, InterruptedException {
		requestSync(new DataInt());
	}
	public void requestSync() throws ExecutionException, InterruptedException {
		requestSync(clientData.version);
	}
	private void requestSync(DataInt version) throws ExecutionException, InterruptedException {
		SyncFromRequest syncRequest = new SyncFromRequest(version);
		Request request = new Request(new RequestType("syncFrom", syncRequest));
		Message message = new Message("request", request);
		String answer = client.request(message.getData());
		followInstruction(answer);
	}
	//TODO: For all: Error
	public Playlist createPlaylist(Path path, List<String> ids, List<String> subIds) throws IOException {
		return createPlaylist(path, ids, subIds, LocalDateTime.now());
	}
	public Playlist createPlaylist(Path path, List<String> ids, List<String> subIds, LocalDateTime now) throws IOException {
		Playlist playlist = fileLogic.createPlaylist(path, ids, subIds);
		if(playlist == null)
			return null;
		
		PlaylistDTO playlistDTO = new PlaylistDTO(playlist);
		PlaylistAction action = new PlaylistAction(now, playlistDTO);
		writeAction("createPlaylist", action);
		return playlist;
	}
	public Session createSession(Path path, List<Playlist> sessionParts, List<String> entryIds, boolean looping, boolean shuffle) throws IOException {
		return createSession(path, sessionParts, entryIds, looping, shuffle, LocalDateTime.now());
	}
	public Session createSession(Path path, List<Playlist> sessionParts, List<String> entryIds, boolean looping, boolean shuffle, LocalDateTime now) throws IOException {
		Session session = fileLogic.createSession(sessionParts, entryIds, path, looping, shuffle);
		if(session == null)
			return null;
		
		SessionAction action = new SessionAction(now, session);
		writeAction("createSession", action);
		return session;
	}
	public void renameSoundtrack(TrackEntry entry, Path newPath) {
		renameSoundtrack(entry, newPath, LocalDateTime.now());
	}
	public void renameSoundtrack(TrackEntry entry, Path newPath, LocalDateTime now) {
		if(!fileLogic.renameSoundtrack(entry, newPath)) return;
		
		RenameItemAction action = new RenameItemAction(now, entry.id, newPath.toString());
		writeAction("renameSoundtrack", action);
	}
	public void renamePlaylist(Playlist playlist, Path newPath) {
		renamePlaylist(playlist, newPath, LocalDateTime.now());
	}
	public void renamePlaylist(Playlist playlist, Path newPath, LocalDateTime now) {
		if(!fileLogic.renamePlaylist(playlist, newPath)) return;
		
		RenameItemAction action = new RenameItemAction(now, playlist.id, newPath.toString());
		writeAction("renamePlaylist", action);
	}
	public void renameSession(Session session, Path newPath) {
		renameSession(session, newPath, LocalDateTime.now());
	}
	public void renameSession(Session session, Path newPath, LocalDateTime now) {
		if(!fileLogic.renameSession(session, newPath)) return;
		
		RenameItemAction action = new RenameItemAction(now, session.id, newPath.toString());
		writeAction("renameSession", action);
	}
	public void deleteSoundtrack(TrackEntry entry) {
		deleteSoundtrack(entry, LocalDateTime.now());
	}
	public void deleteSoundtrack(TrackEntry entry, LocalDateTime now)  {
		if(!fileLogic.deleteSoundtrack(entry)) return;
		
		DeleteItemAction action = new DeleteItemAction(now, entry.id);
		writeAction("deleteSoundtrack", action);
	}
	public void deletePlaylist(Playlist playlist) {
		deletePlaylist(playlist, LocalDateTime.now());
	}
	public void deletePlaylist(Playlist playlist, LocalDateTime now)  {
		if(!fileLogic.deletePlaylist(playlist)) return;
		
		DeleteItemAction action = new DeleteItemAction(now, playlist.id);
		writeAction("deletePlaylist", action);
	}
	public void deleteSession(Session session) {
		deleteSession(session, LocalDateTime.now());
	}
	public void deleteSession(Session session, LocalDateTime now)  {
		if(!fileLogic.deleteSession(session)) return;
		
		DeleteItemAction action = new DeleteItemAction(now, session.id);
		writeAction("deleteSession", action);
	}
	public void addSoundtrackToPlaylist(DataPlaylistEntry dpe, Playlist playlist) {
		addSoundtrackToPlaylist(dpe, playlist, LocalDateTime.now());
	}
	public void addSoundtrackToPlaylist(DataPlaylistEntry dpe, Playlist playlist, LocalDateTime now) {
		List<DataPlaylistEntry> prevPlaylist = new ArrayList<>(playlist.get());
		if(!fileLogic.addSoundtrackTo(dpe, playlist)) return;
		
		AddSoundtrackToAction action = new AddSoundtrackToAction(now, playlist.id, prevPlaylist, dpe);
		writeAction("addSoundtrackToPlaylist",  action);
	}
	public void addSoundtrackToSession(DataPlaylistEntry dpe, Session session) {
		addSoundtrackToSession(dpe, session, LocalDateTime.now());
	}
	public void addSoundtrackToSession(DataPlaylistEntry dpe, Session session, LocalDateTime now) {
		List<DataPlaylistEntry> prevSession = new ArrayList<>(session.get());
		if(!fileLogic.addSoundtrackTo(dpe, session)) return;
		
		AddSoundtrackToAction action = new AddSoundtrackToAction(now, session.id, prevSession, dpe);
		writeAction("addSoundtrackToSession",  action);
	}
	//TODO removeSoundtrackFromSession
	public void removeSoundtrackFrom(String entryId, Playlist playlist) {
		removeSoundtrackFrom(entryId, playlist, LocalDateTime.now());
	}
	public void removeSoundtrackFrom(String entryId, Playlist playlist, LocalDateTime now) {
		if(!fileLogic.removeSoundtrackFrom(entryId, playlist)) return;
		
		RemoveSoundtrackFromAction action = new RemoveSoundtrackFromAction(now, entryId, playlist.id);
		writeAction("removeSoundtrackFrom",  action);
	}
	public void linkEntryTo(Playlist playlist, DataPlaylistEntry dpe, DataString linkToId) {
		linkEntryTo(playlist, dpe, linkToId, LocalDateTime.now());
	}
	public void linkEntryTo(Playlist playlist, DataPlaylistEntry dpe, DataString linkToId, LocalDateTime now) {
		if(!fileLogic.linkEntryTo(dpe, linkToId.get())) return;
		
		LinkEntryToAction action = new LinkEntryToAction(now, playlist.id, dpe.id, linkToId);
		writeAction("linkEntryTo", action);
	}
	public void addSubplaylist(Playlist playlist, String subplaylistId) {
		addSubplaylist(playlist, subplaylistId, LocalDateTime.now());
	}
	public void addSubplaylist(Playlist playlist, String subplaylistId, LocalDateTime now) {
		List<DataString> prevSubplaylists = new ArrayList<>(playlist.getSubPlaylists());
		if(!fileLogic.addSubplaylist(playlist, subplaylistId)) return;
		
		AddSubplaylistToAction action = new AddSubplaylistToAction(now, playlist.id, prevSubplaylists, subplaylistId);
		writeAction("addSubplaylist", action);
	}
	public void removeSubplaylist(Playlist playlist, String subplaylistId) {
		removeSubplaylist(playlist, subplaylistId, LocalDateTime.now());
	}
	public void removeSubplaylist(Playlist playlist, String subplaylistId, LocalDateTime now) {
		if(!fileLogic.removeSubplaylist(playlist, subplaylistId)) return;
		
		RemoveSubplaylistFromAction action = new RemoveSubplaylistFromAction(now, playlist.id, subplaylistId);
		writeAction("removeSubplaylist", action);
	}
	public void shuffle(Session session, boolean keepActive) {
		shuffle(session, keepActive, LocalDateTime.now());
	}
	public void shuffle(Session session, boolean keepActive, LocalDateTime now) {
		fileLogic.shuffle(session, keepActive);
		
		SessionAction action = new SessionAction(now, session);
		writeAction("setSession", action);
	}
	
	private void writeAction(String actionType, GenericAction action) {
		Change change = new Change(clientData.version, new Action(actionType, action));
		Message message = new Message("change", change);
		client.instruct(message.getData());
	}
	
	public ClientData getClientData() {
		return clientData;
	}
	
}
