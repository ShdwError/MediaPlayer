package Tools.Core.Files;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import Tools.Core.Files.Data.DataAdapter;
import Tools.Core.Files.Data.DataContainer;
import Tools.Core.Files.Data.DataType;
import Tools.Core.Files.Data.DataTypes.DataString;
import Tools.Core.Files.Data.Exceptions.DataTypeException;
import Tools.Core.Files.Generics.GenericDataSystem;
import Tools.Core.Files.Generics.GenericFileManager;

public class DataSystem<D extends DataAdapter> implements GenericDataSystem<D> {
	private GenericFileManager fileManager;
	private DataContainer<D> dataContainer;
	private Supplier<D> supplier;
	public DataSystem(GenericFileManager fileManager, Supplier<D> supplier) {
		this.fileManager = fileManager;
		
		this.supplier = supplier;
	}
	@Override
	public void read() throws IOException, DataTypeException {
		List<String> lines = fileManager.read();
		dataContainer = new DataContainer<>(supplier.get());
		dataContainer.adapter.dataSystem = this;
		for(String s: lines) {
			String[] split = Util.split(s);
			String sign = split[0];
			String data = split[1];
			dataContainer.setData(sign, data);
		}
	}
	@Override
	public void save() throws IOException {
		if(dataContainer == null)
			return;
		List<String> lines = new ArrayList<>();
		dataContainer.data.forEach((sign, data) -> {
			lines.add(sign + ":" + data.getData());
		});
		fileManager.write(lines);
	}
	
	public D getOrCreate() {
		if(dataContainer != null)
			return dataContainer.adapter;
		return createNewDataContainer();
	}
	public D get() {
		if(dataContainer == null) 
			return null;
		return dataContainer.adapter;
	}
	public D createNewDataContainer() {
		if(dataContainer != null) return null;
		dataContainer = new DataContainer<>(supplier.get());
		
		dataContainer.adapter.dataSystem = this;
		return dataContainer.adapter;
	}
	public D addDataContainer(D adapterInstance) {
		dataContainer = new DataContainer<>(adapterInstance);
		adapterInstance.dataSystem = this;
		return adapterInstance;
	}
	@Override
	public void changeFileManager(GenericFileManager fileManager) {
		this.fileManager = fileManager;
	}
	@Override
	public GenericFileManager getFileManager() {
		return fileManager;
	}
}
