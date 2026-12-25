package org.mediaplayer.android.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import org.mediaplayer.android.R;

import java.util.ArrayList;
import java.util.List;

public class AddToSearchAdapter extends RecyclerView.Adapter<AddToSearchAdapter.ViewHolder> {
    private List<AddToItem> items;
    private List<AddToItem> visible;
    private OnItemClick listener;

    private String filter;

    public AddToSearchAdapter(List<AddToItem> items, OnItemClick listener) {
        this.items = items;
        this.visible = items;
        this.listener = listener;

        this.filter = "";

    }
    public void filterBy(String filter) {
        this.filter = filter.toLowerCase();
        filter();
    }
    public void filter() {
        visible = new ArrayList<>();
        for(AddToItem item : items) {
            if(item.name.toLowerCase().contains(filter)) {
                visible.add(item);
            }
        }

        notifyDataSetChanged();
    }
    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup viewGroup, int viewType) {
        View view = LayoutInflater.from(viewGroup.getContext())
                .inflate(R.layout.add_to_searchitem, viewGroup, false);
        return new AddToSearchAdapter.ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int pos) {
        AddToItem item = visible.get(pos);

        holder.checkBox.setOnCheckedChangeListener(null);

        holder.checkBox.setChecked(item.checked);
        holder.checkBox.setText(item.name);

        holder.checkBox.setOnCheckedChangeListener((buttonView, isChecked) -> {
            item.checked = isChecked;
            if(listener != null) listener.onClick(item);
        });
    }

    @Override
    public int getItemCount() {
        return visible.size();
    }

    public class ViewHolder extends RecyclerView.ViewHolder {
        CheckBox checkBox;
        LinearLayout layout;
        public ViewHolder(@NonNull View view) {
            super(view);

            this.checkBox = view.findViewById(R.id.item_checkbox);
            this.layout = view.findViewById(R.id.layout);
        }
    }
    public interface OnItemClick {
        void onClick(AddToItem item);
    }
}
