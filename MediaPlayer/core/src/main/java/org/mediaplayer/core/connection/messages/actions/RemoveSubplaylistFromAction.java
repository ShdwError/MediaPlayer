package org.mediaplayer.core.connection.messages.actions;

import java.time.LocalDateTime;

import org.mediaplayer.core.connection.dtos.PlaylistDTO;
import org.mediaplayer.core.connection.messages.ActionKey;
import org.mediaplayer.core.connection.messages.GenericAction;

import Tools.Core.Files.Data.DataTypes.DataDate;
import Tools.Core.Files.Data.DataTypes.DataString;

public class RemoveSubplaylistFromAction extends GenericAction {
	private DataString playlistId;
	private DataString subplaylistId;
	public RemoveSubplaylistFromAction() {
		this.date = new DataDate();
		this.playlistId = new DataString();
		this.subplaylistId = new DataString();
		createData(date, playlistId, subplaylistId);
	}
	public RemoveSubplaylistFromAction(LocalDateTime dateTime, String playlistId, String subplaylistId) {
		this(new DataDate(dateTime), new DataString(playlistId), new DataString(subplaylistId));
	}
	public RemoveSubplaylistFromAction(DataDate date, DataString playlistId, DataString subplaylistId) {
		this.date = date;
		this.playlistId = playlistId;
		this.subplaylistId = subplaylistId;
		createData(date, playlistId, subplaylistId);
		created = true;
	}
	@Override
	public ActionKey getKey() {
		return new ActionKey(getDataType(), playlistId, subplaylistId);
	}
	public String getPlaylistId() {
		return playlistId.get();
	}
	public String getSubplaylistId() {
		return subplaylistId.get();
	}
}
