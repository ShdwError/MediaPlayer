package org.mediaplayer.server;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Random;

import org.mediaplayer.core.Session;
import org.mediaplayer.desktop.DesktopFileLogic;

import Tools.Core.Files.Generics.GenericFileTree;

public class ClientFileLogicMock extends DesktopFileLogic {

	public ClientFileLogicMock() throws IOException {
		super(Path.of(""));
		audio = new AudioMock();
	}
	@Override
	public GenericFileTree createFileTree() throws IOException {
		return new FileTreeMock();
	}
	@Override
	public void shuffle(Session session, boolean keepActive) {
		session.shuffle(keepActive, new Random(999));
	}
}
