package com.mahraganelkraza.competition;

import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class UserDashboardActivity extends AppCompatActivity {

    private FirebaseFirestore db;
    private FirebaseAuth auth;
    private TextView userTeamText, standingsText, upcomingMatchText, teamMembersText, opponentMembersText;

    private String currentGroupId = null;
    private String currentUserEmail = null;

    private Map<String, String> emailToFullName = new HashMap<>();

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_user_dashboard);

        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        userTeamText = findViewById(R.id.userTeamText);
        standingsText = findViewById(R.id.standingsText);
        upcomingMatchText = findViewById(R.id.upcomingMatchText);
        teamMembersText = findViewById(R.id.teamMembersText);
        opponentMembersText = findViewById(R.id.opponentMembersText);

        FirebaseUser user = auth.getCurrentUser();
        if (user != null) {
            currentUserEmail = user.getEmail();
            loadUsersFullNames();
        }

        fetchStandings();
    }

    private void loadUsersFullNames() {
        db.collection("users").get().addOnSuccessListener(snapshot -> {
            for (DocumentSnapshot doc : snapshot) {
                String email = doc.getString("email");
                String first = doc.getString("first_name");
                String last = doc.getString("last_name");
                if (email != null && first != null && last != null) {
                    emailToFullName.put(email, first + " " + last);
                }
            }
            if (currentUserEmail != null) {
                fetchUserTeam(currentUserEmail);
            }
        }).addOnFailureListener(e -> {
            Toast.makeText(this, "Failed to load user names", Toast.LENGTH_SHORT).show();
        });
    }

    private void fetchUserTeam(String email) {
        db.collection("Groups").get().addOnSuccessListener(querySnapshot -> {
            for (DocumentSnapshot doc : querySnapshot) {
                List<String> members = (List<String>) doc.get("members");
                if (members != null && members.contains(email)) {
                    String groupName = doc.getString("Group_name");
                    currentGroupId = doc.getId();

                    userTeamText.setText(groupName);

                    StringBuilder memberNames = new StringBuilder("\n");
                    for (String memberEmail : members) {
                        memberNames.append("• ").append(emailToFullName.getOrDefault(memberEmail, memberEmail)).append("\n");
                    }
                    teamMembersText.setText(memberNames.toString().trim());

                    fetchUpcomingMatches(currentGroupId);
                    break;
                }
            }
        });
    }

    private void fetchUpcomingMatches(String groupId) {
        db.collection("Matches")
                .whereEqualTo("finished", false)
                .get().addOnSuccessListener(querySnapshot -> {
                    int remainingMatches = 0;
                    for (DocumentSnapshot doc : querySnapshot) {
                        String g1 = doc.getString("Group_id_1");
                        String g2 = doc.getString("Group_id_2");

                        if (groupId.equals(g1) || groupId.equals(g2)) {
                            remainingMatches++;
                        }
                    }

                    upcomingMatchText.setText("Remaining Matches: " + remainingMatches);

                    // Also show details of next match if any
                    for (DocumentSnapshot doc : querySnapshot) {
                        String g1 = doc.getString("Group_id_1");
                        String g2 = doc.getString("Group_id_2");

                        if (groupId.equals(g1) || groupId.equals(g2)) {
                            String opponentId = groupId.equals(g1) ? g2 : g1;
                            String gameId = doc.getString("Game_id");

                            fetchOpponentAndGame(opponentId, gameId);
                            fetchOpponentMembers(opponentId);
                            return;
                        }
                    }

                    opponentMembersText.setText("No upcoming matches");
                });
    }

    private void fetchOpponentAndGame(String opponentId, String gameId) {
        db.collection("Groups").document(opponentId).get().addOnSuccessListener(opponentDoc -> {
            String opponentName = opponentDoc.getString("Group_name");
            if (gameId != null) {
                db.collection("games").document(gameId).get().addOnSuccessListener(gameDoc -> {
                    String gameName = gameDoc.getString("Game_name");
                    upcomingMatchText.append("\nNext Match vs " + opponentName + "\nGame: " + gameName);
                }).addOnFailureListener(e -> {
                    upcomingMatchText.append("\nNext Match vs " + opponentName + "\nGame info unavailable");
                });
            } else {
                upcomingMatchText.append("\nNext Match vs " + opponentName);
            }
        });
    }

    private void fetchStandings() {
        db.collection("Groups").orderBy("points", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .get().addOnSuccessListener(querySnapshot -> {
                    StringBuilder standings = new StringBuilder("\n");
                    for (QueryDocumentSnapshot doc : querySnapshot) {
                        standings.append(doc.getString("Group_name"))
                                .append(" - ")
                                .append(doc.getLong("points")).append(" points\n");
                    }
                    standingsText.setText(standings.toString());
                });
    }

    private void fetchOpponentMembers(String opponentId) {
        db.collection("Groups").document(opponentId).get().addOnSuccessListener(doc -> {
            List<String> members = (List<String>) doc.get("members");
            if (members != null) {
                StringBuilder names = new StringBuilder("\n");
                for (String email : members) {
                    names.append("• ").append(emailToFullName.getOrDefault(email, email)).append("\n");
                }
                opponentMembersText.setText(names.toString().trim());
            }
        });
    }
}
