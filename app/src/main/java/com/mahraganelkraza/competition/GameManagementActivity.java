package com.mahraganelkraza.competition;

import android.content.DialogInterface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GameManagementActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private FloatingActionButton addGameButton;
    private FirebaseFirestore db;
    private List<DocumentSnapshot> gameDocs = new ArrayList<>();
    private GameAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_game_management);

        recyclerView = findViewById(R.id.gamesRecyclerView);
        addGameButton = findViewById(R.id.addGameBtn);

        db = FirebaseFirestore.getInstance();

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new GameAdapter(gameDocs, this::showEditDialog, this::deleteGame);
        recyclerView.setAdapter(adapter);

        addGameButton.setOnClickListener(v -> showAddDialog());

        loadGames();
    }

    private void loadGames() {
        db.collection("games").get().addOnSuccessListener(snapshot -> {
            gameDocs.clear();
            gameDocs.addAll(snapshot.getDocuments());
            adapter.notifyDataSetChanged();
        });
    }

    private void showAddDialog() {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_edit_game, null);
        EditText nameInput = dialogView.findViewById(R.id.gameNameInput);
        EditText locationInput = dialogView.findViewById(R.id.gameLocationInput);
        EditText conditionInput = dialogView.findViewById(R.id.gameConditionInput);

        new AlertDialog.Builder(this)
                .setTitle("Add New Game")
                .setView(dialogView)
                .setPositiveButton("Add", (dialog, which) -> {
                    String name = nameInput.getText().toString().trim();
                    String location = locationInput.getText().toString().trim();
                    String condition = conditionInput.getText().toString().trim();

                    if (name.isEmpty() || location.isEmpty()) {
                        Toast.makeText(this, "Please fill all required fields", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    Map<String, Object> game = new HashMap<>();
                    game.put("Game_name", name);
                    game.put("Game_location", location);
                    game.put("conditions", condition);

                    db.collection("games").add(game).addOnSuccessListener(doc -> {
                        Toast.makeText(this, "Game added", Toast.LENGTH_SHORT).show();
                        loadGames();
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showEditDialog(DocumentSnapshot gameDoc) {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_edit_game, null);
        EditText nameInput = dialogView.findViewById(R.id.gameNameInput);
        EditText locationInput = dialogView.findViewById(R.id.gameLocationInput);
        EditText conditionInput = dialogView.findViewById(R.id.gameConditionInput);

        nameInput.setText(gameDoc.getString("Game_name"));
        locationInput.setText(gameDoc.getString("Game_location"));
        conditionInput.setText(gameDoc.getString("conditions"));

        new AlertDialog.Builder(this)
                .setTitle("Edit Game")
                .setView(dialogView)
                .setPositiveButton("Update", (dialog, which) -> {
                    String name = nameInput.getText().toString().trim();
                    String location = locationInput.getText().toString().trim();
                    String condition = conditionInput.getText().toString().trim();

                    Map<String, Object> update = new HashMap<>();
                    update.put("Game_name", name);
                    update.put("Game_location", location);
                    update.put("conditions", condition);

                    db.collection("games").document(gameDoc.getId()).update(update)
                            .addOnSuccessListener(unused -> {
                                Toast.makeText(this, "Game updated", Toast.LENGTH_SHORT).show();
                                loadGames();
                            });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void deleteGame(DocumentSnapshot gameDoc) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Game")
                .setMessage("Are you sure you want to delete this game?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    db.collection("games").document(gameDoc.getId()).delete()
                            .addOnSuccessListener(unused -> {
                                Toast.makeText(this, "Game deleted", Toast.LENGTH_SHORT).show();
                                loadGames();
                            });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
