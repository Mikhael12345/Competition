package com.mahraganelkraza.competition;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.common.base.MoreObjects;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MatchesActivity extends AppCompatActivity {

    private RecyclerView matchesRecyclerView;
    private MatchAdapter adapter;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_matches);

        matchesRecyclerView = findViewById(R.id.matchesRecyclerView);
        matchesRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        db = FirebaseFirestore.getInstance();

        loadMatches();
    }

    private void loadMatches() {
        db.collection("Matches")
                .whereEqualTo("finished", false)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    List<MatchModel> matches = new ArrayList<>();

                    for (QueryDocumentSnapshot matchDoc : querySnapshot) {
                        String groupId1 = matchDoc.getString("Group_id_1");
                        String groupId2 = matchDoc.getString("Group_id_2");
                        String matchId = matchDoc.getId();
                        String gameId = matchDoc.getString("Game_id");

                        if (groupId1 == null || groupId2 == null) continue;

                        db.collection("Groups").document(groupId1).get().addOnSuccessListener(team1Doc -> {
                            db.collection("Groups").document(groupId2).get().addOnSuccessListener(team2Doc -> {
                                String teamName1 = team1Doc.getString("Group_name");
                                String teamName2 = team2Doc.getString("Group_name");

                                matches.add(new MatchModel(matchId, groupId1, groupId2, teamName1, teamName2, gameId));

                                // Refresh adapter after all matches loaded
                                if (matches.size() == querySnapshot.size()) {
                                    adapter = new MatchAdapter(matches, MatchesActivity.this);
                                    matchesRecyclerView.setAdapter(adapter);
                                }
                            });
                        });
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Failed to load matches: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }


    private void showScoreDialog(MatchModel match) {
        db.collection("games").document(match.gameId).get().addOnSuccessListener(gameDoc -> {
            String gameName = gameDoc.getString("Game_name");

            View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_score_input, null);
            EditText score1Input = dialogView.findViewById(R.id.score1Input);
            EditText score2Input = dialogView.findViewById(R.id.score2Input);

            new AlertDialog.Builder(this)
                    .setTitle("Assign Scores\nGame: " + gameName)
                    .setView(dialogView)
                    .setPositiveButton("Submit", (dialog, which) -> {
                        if (score1Input.getText().toString().isEmpty() || score2Input.getText().toString().isEmpty()) {
                            Toast.makeText(MatchesActivity.this, "Please enter the scores", Toast.LENGTH_SHORT).show();
                            return;
                        }

                        int score1 = Integer.parseInt(score1Input.getText().toString().trim());
                        int score2 = Integer.parseInt(score2Input.getText().toString().trim());

                        List<String> winners = new ArrayList<>();
                        if (score1 >= 20) winners.add(match.groupId1);
                        if (score2 >= 20) winners.add(match.groupId2);

                        Map<String, Object> update = new HashMap<>();
                        update.put("score1", score1);
                        update.put("score2", score2);
                        update.put("winners", winners);
                        update.put("finished", true);

                        db.collection("Matches").document(match.matchId).update(update)
                                .addOnSuccessListener(unused -> {
                                    Toast.makeText(this, "Match updated!", Toast.LENGTH_SHORT).show();

                                    // Always update team points
                                    updateTeamPoints(match.groupId1, score1);
                                    updateTeamPoints(match.groupId2, score2);

                                    loadMatches(); // refresh list
                                });
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        }).addOnFailureListener(e -> {
            Toast.makeText(this, "Failed to load game info", Toast.LENGTH_SHORT).show();
        });
    }




    private void updateTeamPoints(String groupId, int score) {
        db.collection("Groups").document(groupId).get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        Long currentPoints = doc.getLong("points");
                        if (currentPoints == null) currentPoints = 0L;

                        long newPoints = currentPoints + score;

                        db.collection("Groups").document(groupId)
                                .update("points", newPoints)
                                .addOnSuccessListener(aVoid -> {
                                    // Optional: Log success or toast
                                    // Toast.makeText(this, "Points updated!", Toast.LENGTH_SHORT).show();
                                })
                                .addOnFailureListener(e -> {
                                    Toast.makeText(this, "Failed to update points: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                });
                    } else {
                        Toast.makeText(this, "Group not found: " + groupId, Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Failed to read group: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }


    private static class MatchModel {
        String matchId, groupId1, groupId2, teamName1, teamName2, gameId;

        MatchModel(String matchId, String groupId1, String groupId2, String teamName1, String teamName2, String gameId) {
            this.matchId = matchId;
            this.groupId1 = groupId1;
            this.groupId2 = groupId2;
            this.teamName1 = teamName1;
            this.teamName2 = teamName2;
            this.gameId = gameId;
        }
    }


    private class MatchAdapter extends RecyclerView.Adapter<MatchAdapter.MatchViewHolder> {
        List<MatchModel> list;
        Context context;

        MatchAdapter(List<MatchModel> list, Context context) {
            this.list = list;
            this.context = context;
        }

        @Override
        public MatchViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(context).inflate(R.layout.item_match, parent, false);
            return new MatchViewHolder(view);
        }

        @Override
        public void onBindViewHolder(MatchViewHolder holder, int position) {
            MatchModel match = list.get(position);
            holder.team1Text.setText(match.teamName1);
            holder.team2Text.setText(match.teamName2);

            holder.itemView.setOnClickListener(v -> showScoreDialog(match));
        }

        @Override
        public int getItemCount() {
            return list.size();
        }

        class MatchViewHolder extends RecyclerView.ViewHolder {
            TextView team1Text, team2Text;

            MatchViewHolder(View itemView) {
                super(itemView);
                team1Text = itemView.findViewById(R.id.team1Text);
                team2Text = itemView.findViewById(R.id.team2Text);
            }
        }
    }
}
