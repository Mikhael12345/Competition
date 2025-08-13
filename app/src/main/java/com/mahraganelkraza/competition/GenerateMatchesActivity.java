package com.mahraganelkraza.competition;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class GenerateMatchesActivity extends AppCompatActivity {

    private FirebaseFirestore db;
    private List<DocumentSnapshot> matchDocs = new ArrayList<>();
    private List<String> matchLabels = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_generate_matches);

        db = FirebaseFirestore.getInstance();

        EditText matchCountInput = findViewById(R.id.matchCountInput2);
        Button generateButton = findViewById(R.id.generateMatchesBtn2);
        generateButton.setOnClickListener(v -> {
            if(matchCountInput.getText().toString().equals("")){
                Toast.makeText(GenerateMatchesActivity.this,"Please Enter the number of matches",Toast.LENGTH_SHORT).show();
            }
            else {
                int numberOfMatches = Integer.parseInt(matchCountInput.getText().toString().trim());
                regenerateMatches(numberOfMatches);
//                matchCountInput.setText("");
            }

        });

    }

    private List<List<String>> generateRandomPairs(List<String> teams, int count) {
        List<List<String>> allPairs = new ArrayList<>();

        for (int i = 0; i < teams.size(); i++) {
            for (int j = i + 1; j < teams.size(); j++) {
                allPairs.add(Arrays.asList(teams.get(i), teams.get(j)));
            }
        }

        List<List<String>> result = new ArrayList<>();
        int totalUnique = allPairs.size();

        while (result.size() < count) {
            Collections.shuffle(allPairs);
            for (List<String> pair : allPairs) {
                if (result.size() >= count) break;
                result.add(new ArrayList<>(pair));
            }
        }
        return result;
    }




    private void regenerateMatches(int numberOfMatches) {
        db.collection("games").get().addOnSuccessListener(gameSnap -> {
            List<DocumentSnapshot> games = gameSnap.getDocuments();

            if (games.isEmpty()) {
                Toast.makeText(this, "No games available", Toast.LENGTH_SHORT).show();
                return;
            }

            // Validate: numberOfMatches must be multiple of game count
            if (numberOfMatches % games.size() != 0) {
                Toast.makeText(this, "Matches must be a multiple of games (" + games.size() + ")", Toast.LENGTH_LONG).show();
                return;
            }

            // Step 1: Reset all team points
            db.collection("Groups").get().addOnSuccessListener(groupSnapshotToReset -> {
                WriteBatch resetBatch = db.batch();
                for (DocumentSnapshot groupDoc : groupSnapshotToReset) {
                    resetBatch.update(groupDoc.getReference(), "points", 0);
                }

                resetBatch.commit().addOnSuccessListener(unusedReset -> {
                    // Step 2: Mark all previous matches as finished
                    db.collection("Matches").get().addOnSuccessListener(existingMatches -> {
                        WriteBatch batch = db.batch();
                        for (DocumentSnapshot match : existingMatches) {
                            batch.update(match.getReference(), "finished", true);
                        }

                        batch.commit().addOnSuccessListener(unused -> {
                            // Step 3: Create new matches
                            db.collection("Groups").get().addOnSuccessListener(groupSnapshot -> {
                                List<String> groupIds = new ArrayList<>();
                                for (DocumentSnapshot groupDoc : groupSnapshot) {
                                    groupIds.add(groupDoc.getId());
                                }

                                List<List<String>> pairs = generateRandomPairs(groupIds, numberOfMatches);
                                Collections.shuffle(pairs); // shuffle before assign

                                for (int i = 0; i < pairs.size(); i++) {
                                    List<String> pair = pairs.get(i);
                                    String gameId = games.get(i % games.size()).getId(); // rotate games

                                    Map<String, Object> matchData = new HashMap<>();
                                    matchData.put("Group_id_1", pair.get(0));
                                    matchData.put("Group_id_2", pair.get(1));
                                    matchData.put("score1", 0);
                                    matchData.put("score2", 0);
                                    matchData.put("finished", false);
                                    matchData.put("timestamp", System.currentTimeMillis());
                                    matchData.put("Game_id", gameId);

                                    db.collection("Matches").add(matchData);
                                }

                                Toast.makeText(this, "Matches regenerated with game assignments", Toast.LENGTH_SHORT).show();
                            });
                        });
                    });
                });
            });
        });
    }

}