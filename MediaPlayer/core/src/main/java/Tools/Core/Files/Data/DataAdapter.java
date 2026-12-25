package Tools.Core.Files.Data;

import java.io.IOException;
import java.util.Map;

import Tools.Core.Files.DataSystem;
import Tools.Core.Files.Generics.GenericDataSystem;

public abstract class DataAdapter {
	public GenericDataSystem dataSystem;
	public abstract void createMapping(Map<String, DataType> data);
	public void save() throws IOException {
		if(dataSystem != null)
			dataSystem.save();
	}

}
