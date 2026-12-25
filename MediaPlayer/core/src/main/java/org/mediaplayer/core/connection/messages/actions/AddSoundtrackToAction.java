package org.mediaplayer.core.connection.messages.actions;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.mediaplayer.core.DataPlaylistEntry;
import org.mediaplayer.core.connection.messages.ActionKey;
import org.mediaplayer.core.connection.messages.GenericAction;

import Tools.Core.Files.Data.DataTypes.DataArray;
import Tools.Core.Files.Data.DataTypes.DataDate;
import Tools.Core.Files.Data.DataTypes.DataString;

public class AddSoundtrackToAction extends GenericAction {
	private DataString playlistId;
	private List<DataPlaylistEntry> playlist;
	private DataPlaylistEntry dpe;
	public AddSoundtrackToAction() {
		setup(new DataDate(), new DataString(), new ArrayList<>(), new DataPlaylistEntry());
	}
	public AddSoundtrackToAction(LocalDateTime dateTime, String playlistId, List<DataPlaylistEntry> playlist, DataPlaylistEntry dpe) {
		this(new DataDate(dateTime), new DataString(playlistId), playlist, dpe);
	}
	public AddSoundtrackToAction(DataDate date, DataString playlistId, List<DataPlaylistEntry> playlist, DataPlaylistEntry dpe) {
		setup(date, playlistId, playlist, dpe);
		created = true;
	}
	private void setup(DataDate date, DataString playlistId, List<DataPlaylistEntry> playlist, DataPlaylistEntry dpe) {
		this.date = date;
		this.playlistId = playlistId;
		this.playlist = playlist;
		this.dpe = dpe;
		
		createData(date, playlistId, new DataArray<DataPlaylistEntry>(DataPlaylistEntry::new, playlist), dpe);
	}
	@Override
	public ActionKey getKey() {
		return new ActionKey(getDataType(), playlistId, dpe.id);
	}
	public String getPlaylistId() {
		return playlistId.get();
	}
	public List<DataPlaylistEntry> getPlaylist() {
		return playlist;
	}
	public DataPlaylistEntry getDpe() {
		return dpe;
	}
}
