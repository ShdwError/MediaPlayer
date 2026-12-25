package org.mediaplayer.android.ui;

import android.annotation.SuppressLint;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import org.mediaplayer.android.AndroidAudio;
import org.mediaplayer.android.AndroidFileLogic;
import org.mediaplayer.android.R;
import org.mediaplayer.core.DataTypes.DataPlaylistEntry;
import org.mediaplayer.core.Playlist;
import org.mediaplayer.core.Session;
import org.mediaplayer.core.TrackEntry;

import java.io.IOException;

public class PlaylistAdapter extends RecyclerView.Adapter<PlaylistAdapter.ViewHolder>
        implements PlaylistMoveCallback.OnItemTouchCallback {
    private Playlist playlist;
    private AndroidFileLogic fileLogic;
    private AndroidAudio audio;

    private int currentlyRunning;

    private OnEntryClick listener;
    private OnEntryOptions onEntryOptions;

    public PlaylistAdapter(Playlist playlist, AndroidFileLogic fileLogic, AndroidAudio audio,
                           OnEntryClick listener, OnEntryOptions onEntryOptions) {
        this.playlist = playlist;
        this.fileLogic = fileLogic;
        this.audio = audio;

        this.currentlyRunning = -1;

        this.listener = listener;
        this.onEntryOptions = onEntryOptions;
    }

    @NonNull
    @Override
    public PlaylistAdapter.ViewHolder onCreateViewHolder(ViewGroup viewGroup, int viewType) {
        View view = LayoutInflater.from(viewGroup.getContext())
                .inflate(R.layout.playlist_item, viewGroup, false);
        return new PlaylistAdapter.ViewHolder(view);
    }

    @Override
    @SuppressLint("RecyclerView")
    public void onBindViewHolder(@NonNull ViewHolder holder, int pos) {
        DataPlaylistEntry dpe = playlist.get(pos);
        TrackEntry entry = fileLogic.soundtracks.get(dpe.id.get());
        if(entry == null) {
            //TODO Error
            return;
        }

        holder.number.setText(String.valueOf(pos));
        holder.name.setText(entry.getName());
        holder.length.setText(audio.formatTime(entry.length.get()));

        if(audio.isRunning() && audio.getCurrentTrack() == entry) {
            currentlyRunning = pos;
            holder.play.setImageResource(R.drawable.pause_button);
        }
        else {
            holder.play.setImageResource(R.drawable.play_arrow);
        }

        holder.play.setOnClickListener(v -> {
            if(audio.getCurrentTrack() == entry) {
                audio.switchRunning();
            }
            else {
                if(audio.isRunning()) {
                    notifyItemChanged(currentlyRunning);
                }
                listener.onClick(entry, holder.getAbsoluteAdapterPosition());
            }
            this.currentlyRunning = holder.getAbsoluteAdapterPosition();
            notifyItemChanged(currentlyRunning);
        });

        holder.menu.setOnClickListener(v -> {
            onEntryOptions.showEntryOptions(dpe);
        });
    }

    @Override
    public int getItemCount() {
        return playlist.size();
    }

    public Playlist getPlaylist() {
        return playlist;
    }

    public void onSoundtrackEnd(TrackEntry entry) {
        if(currentlyRunning >= 0 && currentlyRunning < playlist.size() &&
                entry.id.equals(playlist.get(currentlyRunning).id.get())) {
            notifyItemChanged(currentlyRunning);
        }
    }

    @Override
    public void onMove(RecyclerView.ViewHolder itemHolder, RecyclerView.ViewHolder targetHolder) {
        ViewHolder item = (ViewHolder) itemHolder;
        ViewHolder target = (ViewHolder) targetHolder;


        int from = item.getBindingAdapterPosition();
        int to = target.getBindingAdapterPosition();
        if(from == to) return;

        Session session = fileLogic.sessions.get(playlist.id);
        if(session != null) {
            if(session.pos.get() == from) {
                session.pos.set(to);
                currentlyRunning = to;
            }
            else if(session.pos.get() == to) {
                session.pos.set(from);
                currentlyRunning = from;
            }
        }

        item.number.setText("" + to);
        target.number.setText("" + from);
        DataPlaylistEntry dpe = playlist.remove(from);

        playlist.addAt(to, dpe);
        notifyItemMoved(from, to);

        try {
            playlist.dataSystem.save();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public class ViewHolder extends RecyclerView.ViewHolder {
        TextView number, name, length;
        ImageView play;
        LinearLayout menu;

        public ViewHolder(View view) {
            super(view);
            this.number = view.findViewById(R.id.track_number);
            this.name = view.findViewById(R.id.track_name);
            this.length = view.findViewById(R.id.track_length);
            this.play = view.findViewById(R.id.track_play);
            this.menu = view.findViewById(R.id.track_menu);
        }
    }

    public interface OnEntryClick {
        void onClick(TrackEntry entry, int pos);
    }
}
