package com.mahraganelkraza.competition;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TeamManagementActivity extends AppCompatActivity {

    private Spinner teamSpinner;
    private EditText teamNameEdit, teamPointsEdit;
    private LinearLayout membersContainer;
    private Button updateButton;

    private FirebaseFirestore db;
    private List<DocumentSnapshot> groupDocs = new ArrayList<>();
    private List<String> groupNames = new ArrayList<>();
    private List<String> allUserEmails = new ArrayList<>();
    private Map<String, String> userFullNameByEmail = new HashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_team_management);

        db = FirebaseFirestore.getInstance();

        teamSpinner = findViewById(R.id.teamSpinner);
        teamNameEdit = findViewById(R.id.teamNameEdit);
        teamPointsEdit = findViewById(R.id.teamPointsEdit);
        membersContainer = findViewById(R.id.membersContainer);
        updateButton = findViewById(R.id.updateTeamButton);

        loadUsers();
        loadTeams();

        teamSpinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> adapterView, View view, int i, long l) {
                if (i >= 0 && i < groupDocs.size()) {
                    showTeamData(groupDocs.get(i));
                }
            }

            @Override
            public void onNothingSelected(android.widget.AdapterView<?> adapterView) {}
        });

        updateButton.setOnClickListener(v -> updateTeam());
    }

    private void loadUsers() {
        db.collection("users").get().addOnSuccessListener(snapshot -> {
            allUserEmails.clear();
            userFullNameByEmail.clear();

            for (DocumentSnapshot doc : snapshot) {
                String email = doc.getString("email");
                String firstName = doc.getString("first_name");
                String lastName = doc.getString("last_name");

                if (email != null) {
                    String fullName = (firstName != null ? firstName : "") + " " + (lastName != null ? lastName : "");
                    fullName = fullName.trim();
                    if (fullName.isEmpty()) fullName = email;

                    userFullNameByEmail.put(email, fullName);
                    allUserEmails.add(email);
                }
            }
        });
    }

    private void loadTeams() {
        db.collection("Groups").get().addOnSuccessListener(snapshot -> {
            groupDocs.clear();
            groupNames.clear();
            for (DocumentSnapshot doc : snapshot) {
                groupDocs.add(doc);
                groupNames.add(doc.getString("Group_name"));
            }
            ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                    android.R.layout.simple_spinner_item, groupNames);
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            teamSpinner.setAdapter(adapter);
        });
    }

    private void showTeamData(DocumentSnapshot teamDoc) {
        String name = teamDoc.getString("Group_name");
        Long points = teamDoc.getLong("points");
        List<String> members = (List<String>) teamDoc.get("members");

        teamNameEdit.setText(name != null ? name : "");
        teamPointsEdit.setText(points != null ? String.valueOf(points) : "0");

        membersContainer.removeAllViews();

        for (String email : allUserEmails) {
            CheckBox cb = new CheckBox(this);
            String fullName = userFullNameByEmail.get(email);
            cb.setText(fullName != null ? fullName : email);
            cb.setTag(email); // keep email as identifier
            cb.setChecked(members != null && members.contains(email));
            membersContainer.addView(cb);
        }
    }

    private void updateTeam() {
        int selectedIndex = teamSpinner.getSelectedItemPosition();
        if (selectedIndex < 0 || selectedIndex >= groupDocs.size()) return;

        DocumentSnapshot teamDoc = groupDocs.get(selectedIndex);
        String docId = teamDoc.getId();

        String name = teamNameEdit.getText().toString().trim();
        String pointsStr = teamPointsEdit.getText().toString().trim();
        int points = pointsStr.isEmpty() ? 0 : Integer.parseInt(pointsStr);

        List<String> selectedMembers = new ArrayList<>();
        for (int i = 0; i < membersContainer.getChildCount(); i++) {
            View view = membersContainer.getChildAt(i);
            if (view instanceof CheckBox) {
                CheckBox cb = (CheckBox) view;
                if (cb.isChecked()) {
                    selectedMembers.add(cb.getTag().toString()); // get email
                }
            }
        }

        // Remove selected users from all other teams
        for (DocumentSnapshot groupDoc : groupDocs) {
            String currentGroupId = groupDoc.getId();
            if (!currentGroupId.equals(docId)) { // Only other teams
                List<String> members = (List<String>) groupDoc.get("members");
                if (members != null && !members.isEmpty()) {
                    boolean changed = false;
                    for (String email : selectedMembers) {
                        if (members.contains(email)) {
                            members.remove(email);
                            changed = true;
                        }
                    }
                    if (changed) {
                        Map<String, Object> update = new HashMap<>();
                        update.put("members", members);
                        db.collection("Groups").document(currentGroupId).update(update);
                    }
                }
            }
        }

        // Update the selected team with new name, points, and members
        Map<String, Object> update = new HashMap<>();
        update.put("Group_name", name);
        update.put("points", points);
        update.put("members", selectedMembers);

        db.collection("Groups").document(docId).update(update)
                .addOnSuccessListener(unused -> {
                    Toast.makeText(this, "Team updated", Toast.LENGTH_SHORT).show();
                    loadTeams(); // Refresh spinner
                })
                .addOnFailureListener(e -> Toast.makeText(this, "Failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

}
