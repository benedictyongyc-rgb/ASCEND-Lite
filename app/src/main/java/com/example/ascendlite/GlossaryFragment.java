package com.example.ascendlite;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class GlossaryFragment extends Fragment {

    private List<Exercise> fullList;
    private List<Exercise> filteredList;
    private GlossaryAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_glossary, container, false);

        RecyclerView recyclerView = view.findViewById(R.id.glossary_recycler_view);
        EditText etSearch = view.findViewById(R.id.et_search_glossary);

        initData();
        filteredList = new ArrayList<>(fullList);
        adapter = new GlossaryAdapter(filteredList);

        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerView.setAdapter(adapter);

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filter(s.toString());
            }
            @Override
            public void afterTextChanged(Editable s) {}
        });

        return view;
    }

    private void initData() {
        fullList = new ArrayList<>();
        fullList.add(new Exercise("Push-ups", "A basic upper body strength exercise performed in a prone position."));
        fullList.add(new Exercise("Squats", "A lower body exercise that targets the thighs, hips and buttocks."));
        fullList.add(new Exercise("Plank", "An isometric core strength exercise that involves maintaining a position similar to a push-up for the maximum possible time."));
        fullList.add(new Exercise("Burpees", "A full body exercise used in strength training and as an aerobic exercise."));
        fullList.add(new Exercise("Lunges", "A single-leg bodyweight exercise that targets your quads, glutes, and hamstrings."));
        fullList.add(new Exercise("Pull-ups", "An upper-body strength exercise where the body is lifted until the chin is above a bar."));
        fullList.add(new Exercise("Dips", "An upper-body strength exercise that targets the triceps, shoulders, and chest."));
        fullList.add(new Exercise("Crunches", "A core exercise that primarily targets the abdominal muscles."));
    }

    private void filter(String query) {
        filteredList.clear();
        if (query.isEmpty()) {
            filteredList.addAll(fullList);
        } else {
            String lowerCaseQuery = query.toLowerCase();
            for (Exercise item : fullList) {
                if (item.name.toLowerCase().contains(lowerCaseQuery)) {
                    filteredList.add(item);
                }
            }
        }
        adapter.notifyDataSetChanged();
    }

    static class Exercise {
        String name;
        String description;
        Exercise(String name, String description) {
            this.name = name;
            this.description = description;
        }
    }

    static class GlossaryAdapter extends RecyclerView.Adapter<GlossaryAdapter.ViewHolder> {
        private List<Exercise> list;
        GlossaryAdapter(List<Exercise> list) { this.list = list; }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new ViewHolder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_glossary_row, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Exercise e = list.get(position);
            holder.tvName.setText(e.name);
            holder.tvDesc.setText(e.description);
        }

        @Override
        public int getItemCount() { return list.size(); }

        static class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvName, tvDesc;
            ViewHolder(View v) {
                super(v);
                tvName = v.findViewById(R.id.tv_exercise_name);
                tvDesc = v.findViewById(R.id.tv_exercise_desc);
            }
        }
    }
}
