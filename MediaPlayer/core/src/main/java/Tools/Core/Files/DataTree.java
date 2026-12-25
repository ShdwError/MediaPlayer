package Tools.Core.Files;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

import Tools.Core.Files.Data.DataAdapter;
import Tools.Core.Files.Data.DataType;
import Tools.Core.Files.Data.DataTypes.DataMap;
import Tools.Core.Files.Data.DataTypes.DataString;
import Tools.Core.Files.Data.Exceptions.DataTypeException;
import Tools.Core.Files.Generics.GenericFileManager;
import Tools.Core.Files.Generics.GenericFileTree;

public class DataTree<E extends DataAdapter> extends DataAdapter {
	private GenericFileTree fileTree;
	
	private GenericFileManager fileManager;
	private DataSystem<DataTree<E>> dataSystem;
	
	private Map<String, DataType> data;
	private Map<DataString, DataString> pathMap;
	private Map<String, E> items;
	
	private boolean deleteOnNoItem;
	private boolean createIfNotThere;
	
	private CreateItemSupplier<E> createItemSupplier;
	private OnPathDataRead onPathDataRead;
	private OnFileManagerPathRead onFileManagerPathRead;
	private OnItemLoaded<E> onItemLoaded;
	public DataTree(GenericFileTree fileTree, String name, CreateItemSupplier<E> createItemSupplier) throws IOException {
		this.fileTree = fileTree;
		
		this.fileManager = fileTree.getOrCreate(Path.of(name + ".txt"));
		this.fileTree.createFolder(Path.of(name));
		this.dataSystem = new DataSystem<>(fileManager, () -> this);
		
		this.data = new HashMap<>();
		this.pathMap = new HashMap<>();
		this.data.put(name, new DataMap<>(DataString::new, DataString::new, pathMap));
		this.items = new HashMap<>();
		
		this.deleteOnNoItem = false;
		this.createIfNotThere = false;
		
		this.createItemSupplier = createItemSupplier;
		this.onPathDataRead = null;
		this.onFileManagerPathRead = (path) -> path;
		this.onItemLoaded = null;
	}
	public void read() throws IOException, DataTypeException {
		dataSystem.read();
		if(onPathDataRead != null)
			onPathDataRead.onRead(pathMap);
		
		List<DataString> toRemove = new ArrayList<>();
		
		pathMap.forEach((id, pathString) -> {
			try {
				Path path = Path.of(pathString.get());
				Path fileTreePath = onFileManagerPathRead.onRead(path);
				GenericFileManager fileManager;
				if(createIfNotThere) {
					fileManager = fileTree.getOrCreate(fileTreePath);
				}
				else {
					fileManager = fileTree.get(fileTreePath);
				}
				if(fileManager == null) {
					if(deleteOnNoItem) toRemove.add(id);
					return;
				}
				
				E entry = createItemSupplier.createItem(path, id.get());
				
				DataSystem<E> entryDataSystem = new DataSystem<>(fileManager, () -> entry);
				entryDataSystem.read();
				
				entryDataSystem.getOrCreate();
				
				if(onItemLoaded != null)
					onItemLoaded.onCreated(entry);
				
				items.put(id.get(), entry);
			}
			catch(IOException | DataTypeException e) {
				//TODO: Error
			}
		});
		
		for(DataString id: toRemove)
			pathMap.remove(id);
	}
	public void addEntry(String id, Path path, E entry) throws IOException {
		addEntry(id, path, entry, true);
	}
	public void addEntry(String id, Path path, E entry, boolean save) throws IOException {
		GenericFileManager fm = fileTree.getOrCreate(onFileManagerPathRead.onRead(path));
		DataSystem<E> entryDataSystem = new DataSystem<>(fm, () -> entry);
		entryDataSystem.addDataContainer(entry);
		
		entryDataSystem.save();
		
		items.put(id, entry);
		pathMap.put(new DataString(id), new DataString(path.toString()));
		
		if(save)
			dataSystem.save();
	}
	public E get(String id) {
		return items.get(id);
	}
	public boolean contains(String id) {
		return items.containsKey(id);
	}
	public void deleteEntry(String id, Path path) throws IOException {
		Path fileTreePath = onFileManagerPathRead.onRead(path);
		if(!fileTreePath.equals(path))
			fileTree.remove(fileTreePath);
		
		fileTree.remove(path);
		pathMap.remove(new DataString(id));
		items.remove(id);
		
		dataSystem.save();
	}
	public boolean renameEntry(E entry, String id, Path oldPath, Path newPath) throws IOException {
		Path oldFileTreePath = onFileManagerPathRead.onRead(oldPath);
		if(!oldFileTreePath.equals( oldPath))
			fileTree.rename(oldPath, newPath);
		
		GenericFileManager newTrackManager = fileTree.rename(oldFileTreePath, onFileManagerPathRead.onRead(newPath));
		entry.dataSystem.changeFileManager(newTrackManager);
		
		pathMap.put(new DataString(id), new DataString(newPath.toString()));
		
		dataSystem.save();
		return true;
	}
	public int size() {
		return items.size();
	}
	
	public Path getPath(String id) {
		DataString pathString = pathMap.get(new DataString(id));
		if(pathString == null)
			return null;
		return Path.of(pathString.get());
	}
	public boolean containsPath(Path path) {
		return pathMap.containsValue(new DataString(path.toString()));
	}
	
	public Collection<E> getAllEntries() {
		return items.values();
	}
	public void forEach(BiConsumer<String, E> consumer) {
		items.forEach(consumer);
	}
	
	
	public void addData(String name, DataType dataType) {
		this.data.put(name, dataType);
	}
	@Override
	public void createMapping(Map<String, DataType> data) {
		data.putAll(this.data);
	}
	
	public void saveSystem() throws IOException {
		dataSystem.save();
	}
	public void save() throws IOException {
		items.forEach((id, entry) -> {
			try {
				entry.save();
			} catch (IOException e) {
				e.printStackTrace();
			}
		});
		dataSystem.save();
	}
	
	public void deleteOnNoItem() {
		this.deleteOnNoItem = true;
	}
	public void createIfNotThere() {
		this.createIfNotThere = true;
	}
	
	public void onPathDataRead(OnPathDataRead onPathDataRead) {
		this.onPathDataRead = onPathDataRead;
	}
	public void onFileManagerSupplier(OnFileManagerPathRead onFileManagerPathRead) {
		this.onFileManagerPathRead = onFileManagerPathRead;
	}
	public void onItemLoaded(OnItemLoaded<E> onItemLoaded) {
		this.onItemLoaded = onItemLoaded;
	}
	
	public interface CreateItemSupplier<E> {
		E createItem(Path path, String id);
	}
	public interface OnPathDataRead {
		void onRead(Map<DataString, DataString> data);
	}
	public interface OnFileManagerPathRead {
		Path onRead(Path originalPath) throws IOException;
	}
	public interface OnItemLoaded<E> {
		void onCreated(E item);
	}
	
	//Dont use if not for Testing purposes
	public Map<String, E> getItems() {
		return items;
	}
}
