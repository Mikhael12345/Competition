package com.mahraganelkraza.competition;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AdminActivity extends AppCompatActivity {

    private FirebaseFirestore db;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin);

        db = FirebaseFirestore.getInstance();

        Button btnWinners = findViewById(R.id.btnWinners);
        btnWinners.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(AdminActivity.this , WinnersActivity.class));
            }
        });
        Button btnGenerateMatches = findViewById(R.id.btnGenerateMatches);
        btnGenerateMatches.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(AdminActivity.this , GenerateMatchesActivity.class));
            }
        });

        Button btnMatches = findViewById(R.id.btnMatches);
        btnMatches.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(AdminActivity.this , MatchesActivity.class));
            }
        });
        Button btnTeams = findViewById(R.id.btnTeams);
        btnTeams.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(AdminActivity.this , TeamManagementActivity.class));
            }
        });
        Button btnGames = findViewById(R.id.btnGames);
        btnGames.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(AdminActivity.this , GameManagementActivity.class));
            }
        });
        Button btnGenerateGroups = findViewById(R.id.btnGenerateGroups);
        btnGenerateGroups.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                generateRandomGroups();
            }
        });
    }
    private void generateRandomGroups() {
        db.collection("games").get().addOnSuccessListener(gameSnap -> {
            int gameCount = gameSnap.size();
            int maxGroups = gameCount * 2;

            db.collection("users").get().addOnSuccessListener(userSnap -> {
                List<String> allUsers = new ArrayList<>();
                for (DocumentSnapshot doc : userSnap) {
                    String email = doc.getString("email");
                    if (email != null) allUsers.add(email);
                }

                int groupCount = Math.min(maxGroups, allUsers.size() / 2 * 2); // ensure even number

                if (groupCount == 0 || groupCount % 2 != 0) {
                    Toast.makeText(this, "Cannot generate groups: not enough users or group count not even", Toast.LENGTH_SHORT).show();
                    return;
                }

                db.collection("Matches").get().addOnSuccessListener(matchesSnap -> {
                    WriteBatch matchBatch = db.batch();
                    for (DocumentSnapshot matchDoc : matchesSnap) {
                        matchBatch.update(matchDoc.getReference(), "finished", true);
                    }

                    matchBatch.commit().addOnSuccessListener(unused -> {

                        db.collection("Groups").get().addOnSuccessListener(groupSnap -> {
                            WriteBatch groupBatch = db.batch();
                            for (DocumentSnapshot doc : groupSnap) {
                                groupBatch.delete(doc.getReference());
                            }

                            groupBatch.commit().addOnSuccessListener(aVoid -> {

                                Collections.shuffle(allUsers);
                                List<List<String>> groupMembers = new ArrayList<>();
                                for (int i = 0; i < groupCount; i++) {
                                    groupMembers.add(new ArrayList<>());
                                }
                                for (int i = 0; i < allUsers.size(); i++) {
                                    groupMembers.get(i % groupCount).add(allUsers.get(i));
                                }

                                CollectionReference groupRef = db.collection("Groups");
                                for (int i = 0; i < groupCount; i++) {
                                    Map<String, Object> group = new HashMap<>();
                                    group.put("Group_name", "Group " + (i + 1));
                                    group.put("points", 0);
                                    group.put("members", groupMembers.get(i));
                                    group.put("Group_image", "");
                                    groupRef.add(group);
                                }

                                Toast.makeText(this, "Groups regenerated successfully", Toast.LENGTH_SHORT).show();
                            });
                        });

                    }).addOnFailureListener(e -> {
                        Toast.makeText(this, "Failed to mark matches as finished: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    });
                });
            });
        });
    }

}