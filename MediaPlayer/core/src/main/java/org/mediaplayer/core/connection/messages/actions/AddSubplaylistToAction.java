package org.mediaplayer.core.connection.messages.actions;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.mediaplayer.core.connection.messages.ActionKey;
import org.mediaplayer.core.connection.messages.GenericAction;

import Tools.Core.Files.Data.DataTypes.DataArray;
import Tools.Core.Files.Data.DataTypes.DataDate;
import Tools.Core.Files.Data.DataTypes.DataString;

public class AddSubplaylistToAction extends GenericAction {
	private DataString playlistId;
	private List<DataString> subplaylists;
	private DataString subplaylistId;
	public AddSubplaylistToAction() {
		setup(new DataDate(), new DataString(), new ArrayList<>(), new DataString());
	}
	public AddSubplaylistToAction(LocalDateTime dateTime, String playlistId, List<DataString> subplaylists, String subplaylistId) {
		this(new DataDate(dateTime), new DataString(playlistId), subplaylists, new DataString(subplaylistId));
	}
	public AddSubplaylistToAction(DataDate date, DataString playlistId, List<DataString> subplaylists, DataString subplaylistId) {
		setup(date, playlistId, subplaylists, subplaylistId);
		created = true;
	}
	public void setup(DataDate date, DataString playlistId, List<DataString> subplaylists, DataString subplaylistId) {
		this.date = date;
		this.playlistId = playlistId;
		this.subplaylists = subplaylists;
		this.subplaylistId = subplaylistId;
		createData(date, playlistId, new DataArray<DataString>(DataString::new, subplaylists), subplaylistId);
	}
	@Override
	public ActionKey getKey() {
		return new ActionKey(getDataType(), playlistId, subplaylistId);
	}
	public String getPlaylistId() {
		return playlistId.get();
	}
	public List<DataString> getSubplaylists() {
		return subplaylists;
	}
	public String getSubplaylistId() {
		return subplaylistId.get();
	}
	
}
