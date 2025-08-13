package com.mahraganelkraza.competition;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.DocumentSnapshot;

import java.util.List;

public class GameAdapter extends RecyclerView.Adapter<GameAdapter.GameViewHolder> {

    public interface OnEditClickListener {
        void onEdit(DocumentSnapshot doc);
    }

    public interface OnDeleteClickListener {
        void onDelete(DocumentSnapshot doc);
    }

    private final List<DocumentSnapshot> games;
    private final OnEditClickListener editListener;
    private final OnDeleteClickListener deleteListener;

    public GameAdapter(List<DocumentSnapshot> games, OnEditClickListener editListener, OnDeleteClickListener deleteListener) {
        this.games = games;
        this.editListener = editListener;
        this.deleteListener = deleteListener;
    }

    @NonNull
    @Override
    public GameViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_game, parent, false);
        return new GameViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull GameViewHolder holder, int position) {
        DocumentSnapshot doc = games.get(position);
        holder.nameText.setText(doc.getString("Game_name"));
        holder.locationText.setText("Location : " + doc.getString("Game_location"));
        holder.conditionText.setText("Conditions :  " + doc.getString("conditions"));

        holder.itemView.setOnClickListener(v -> editListener.onEdit(doc));
        holder.itemView.setOnLongClickListener(v -> {
            deleteListener.onDelete(doc);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return games.size();
    }

    static class GameViewHolder extends RecyclerView.ViewHolder {
        TextView nameText, locationText, conditionText;

        GameViewHolder(@NonNull View itemView) {
            super(itemView);
            nameText = itemView.findViewById(R.id.gameTitle);
            locationText = itemView.findViewById(R.id.gameLocation);
            conditionText = itemView.findViewById(R.id.gameCondition);
        }
    }
}
