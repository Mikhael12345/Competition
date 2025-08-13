package com.mahraganelkraza.competition;

import android.util.Log;

import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GroupGenerator {

    public static void generateGroupsFromMembers(List<String> members, int numGroups) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();

        Collections.shuffle(members);

        List<List<String>> groupedMembers = new ArrayList<>();
        for (int i = 0; i < numGroups; i++) {
            groupedMembers.add(new ArrayList<>());
        }

        for (int i = 0; i < members.size(); i++) {
            groupedMembers.get(i % numGroups).add(members.get(i));
        }

        for (int i = 0; i < groupedMembers.size(); i++) {
            Map<String, Object> groupData = new HashMap<>();
            groupData.put("Group_name", "Group " + (i + 1));
            groupData.put("points", 0);
            groupData.put("members", groupedMembers.get(i));

            db.collection("Groups")
                    .add(groupData)
                    .addOnSuccessListener(doc -> Log.d("GroupGen", "Group added: " + doc.getId()))
                    .addOnFailureListener(e -> Log.e("GroupGen", "Error: " + e.getMessage()));
        }
    }
}

