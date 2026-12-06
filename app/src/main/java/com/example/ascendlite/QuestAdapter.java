package com.example.ascendlite;

import android.annotation.SuppressLint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class QuestAdapter extends RecyclerView.Adapter<QuestAdapter.QuestViewHolder> {
    private final List<Quest> questList;
    private final OnItemClickListener editListener;
    private final OnItemLongClickListener longClickListener;

    public interface OnItemClickListener {
        void onItemClick(Quest quest);
    }

    public interface OnItemLongClickListener {
        void onItemLongClick(Quest quest);
    }

    public interface OnOptionsClickListener {
        void onOptionsClick(Quest quest, View view);
    }

    private final OnOptionsClickListener optionsListener;

    public QuestAdapter(List<Quest> questList, OnItemClickListener editListener, OnItemLongClickListener longClickListener, OnOptionsClickListener optionsListener) {
        this.questList = questList;
        this.editListener = editListener;
        this.longClickListener = longClickListener;
        this.optionsListener = optionsListener;
    }

    @NonNull
    @Override
    public QuestViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_quest_row, parent, false);
        return new QuestViewHolder(view);
    }

    @SuppressLint("SetTextI18n")
    @Override
    public void onBindViewHolder(@NonNull QuestViewHolder holder, int position) {
        Quest quest = questList.get(position);
        holder.tvQuestName.setText(quest.name);
        holder.tvQuestDetails.setText(quest.type + " | " + quest.difficulty);
        holder.tvQuestProgress.setText(quest.completedReps + "/" + quest.assignedReps);

        holder.itemView.setOnClickListener(v -> editListener.onItemClick(quest));
        holder.itemView.setOnLongClickListener(v -> {
            longClickListener.onItemLongClick(quest);
            return true;
        });

        holder.btnOptions.setOnClickListener(v -> optionsListener.onOptionsClick(quest, v));
    }

    @Override
    public int getItemCount() {
        return questList.size();
    }

    static class QuestViewHolder extends RecyclerView.ViewHolder {
        TextView tvQuestName, tvQuestDetails, tvQuestProgress;
        View btnOptions;

        public QuestViewHolder(@NonNull View itemView) {
            super(itemView);
            tvQuestName = itemView.findViewById(R.id.tv_quest_name);
            tvQuestDetails = itemView.findViewById(R.id.tv_quest_details);
            tvQuestProgress = itemView.findViewById(R.id.tv_quest_progress);
            btnOptions = itemView.findViewById(R.id.btn_quest_options);
        }
    }
}
