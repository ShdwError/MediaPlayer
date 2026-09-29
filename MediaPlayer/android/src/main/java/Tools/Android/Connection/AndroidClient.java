package Tools.Android.Connection;

import org.mediaplayer.core.Interfaces.ClientConnectionManager;

import Tools.Core.Connection.Connactable;
import Tools.Core.Connection.Endpoint;
import Tools.Core.Util.Threadsystem;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;

public class AndroidClient extends Endpoint implements Connactable {
	private Threadsystem threadSystem;
	private ClientConnectionManager connectionManager;
	
	private OkHttpClient httpClient;
	private WebSocket webSocket;

	
	private final String host;
    private final int port;
    private final String name;

    private ClientStatus status;
	
	public AndroidClient(String host, int port, String name, Threadsystem threadSystem, ClientConnectionManager connectionManager) {
        super(threadSystem);
        this.threadSystem = threadSystem;
		this.connectionManager = connectionManager;
		this.status = ClientStatus.WAITING;
		
		this.host = host;
        this.port = port;
        this.name = name;

        this.httpClient = new OkHttpClient();
	}
	
	public void connect() {
		if(status != ClientStatus.WAITING)
			return;
		status = ClientStatus.CONNECTING;
		Request request = new Request.Builder()
				.url("ws://" + host + ":" + port + "/" + name)
				.build();

		webSocket = httpClient.newWebSocket(request, new WebSocketListener() {
			@Override
			public void onOpen(WebSocket newWebSocket, Response response) {
				status = ClientStatus.CONNECTED;
				webSocket = newWebSocket;
				threadSystem.multiThread(AndroidClient.this::onOpen);
			}
			@Override
			public void onMessage(WebSocket webSocket, String text) {
				onText(text);
			}
			@Override
			public void onClosed(WebSocket webSocket, int code, String reason) {
				onClose(code, reason);
			}
			@Override
			public void onFailure(WebSocket webSocket, Throwable t, Response response) {
				onClose(-1, t.getMessage());
			}
		});
	}

    public void close() {
		status = ClientStatus.CLOSED;

        if(webSocket != null)
            webSocket.close(1000, "Client closed");
    }
	@Override
	public void onOpen() {
		connectionManager.connectionCreated();
	}
	@Override
	public void onClose(int statusCode, String reason) {
		this.webSocket = null;
		this.status = ClientStatus.WAITING;
		connectionManager.onDisconnect(statusCode, reason);
	}
	@Override
	public void onInstruction(String request) {
		connectionManager.followInstruction(request);
	}
	@Override
	public String onRequest(String request) {
		return connectionManager.answerRequest(request);
	}
	@Override
	public void write(String s) {
		if(webSocket == null || s == null)
			return;
		webSocket.send(s);
	}
	public enum ClientStatus {
		WAITING,
		CONNECTED,
		CONNECTING,
		CLOSED
	}
}