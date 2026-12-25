package Tools.Core.Files.Generics;

import java.io.IOException;

import Tools.Core.Files.Data.DataAdapter;
import Tools.Core.Files.Data.Exceptions.DataTypeException;

public interface GenericDataSystem<D extends DataAdapter> {
	void read() throws IOException, DataTypeException;
	void save() throws IOException;
	void changeFileManager(GenericFileManager fileManager);
	GenericFileManager getFileManager();
}
