package org.mediaplayer.android.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.SearchView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.mediaplayer.android.R;

import java.util.List;

public class AddToDialogFragment extends DialogFragment {
    private TextView text;
    private SearchView itemSearch;
    private RecyclerView itemSearchList;

    private List<AddToItem> items;
    private String name;

    private AddToSearchAdapter searchAdapter;
    private AddToSearchAdapter.OnItemClick listener;
    public AddToDialogFragment(List<AddToItem> items, String name, AddToSearchAdapter.OnItemClick listener) {
        this.items = items;
        this.name = name;
        this.listener = listener;
    }
    @Override
    public void onStart() {
        super.onStart();

        if(getDialog() != null) {
            int width = (int) (getResources().getDisplayMetrics().widthPixels * 0.9);
            int height = (int) (getResources().getDisplayMetrics().heightPixels * 0.8);

            getDialog().getWindow().setLayout(width, height);
        }
    }
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.add_to_content, container, false);
    }
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        this.text = view.findViewById(R.id.text);
        this.text.setText("Add " + name + " to");

        this.itemSearchList = view.findViewById(R.id.item_search_list);
        this.itemSearchList.setLayoutManager(new LinearLayoutManager(requireContext()));
        this.searchAdapter = new AddToSearchAdapter(items, listener);
        this.itemSearchList.setAdapter(searchAdapter);

        this.itemSearch = view.findViewById(R.id.item_search);
        this.itemSearch.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextChange(String newText) {
                searchAdapter.filterBy(newText);
                return false;
            }

            @Override
            public boolean onQueryTextSubmit(String query) {
                searchAdapter.filterBy(query);
                return false;
            }
        });
    }
}
