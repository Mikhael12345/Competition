package com.mahraganelkraza.competition;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class WinnersActivity extends AppCompatActivity {

    private RecyclerView winnersRecyclerView;
    private FirebaseFirestore db;
    private WinnersAdapter adapter;
    private List<TeamModel> teamList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_winners);

        winnersRecyclerView = findViewById(R.id.winnersRecyclerView);
        winnersRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new WinnersAdapter(teamList);
        winnersRecyclerView.setAdapter(adapter);

        db = FirebaseFirestore.getInstance();
        loadTeams();
    }

    private void loadTeams() {
        db.collection("Groups").get().addOnSuccessListener(snapshot -> {
            teamList.clear();
            for (DocumentSnapshot doc : snapshot) {
                String name = doc.getString("Group_name");
                Long points = doc.getLong("points");

                if (name != null && points != null) {
                    teamList.add(new TeamModel(name, points.intValue()));
                }
            }
            // Sort descending by points (highest first)
            teamList.sort((t1, t2) -> Integer.compare(t2.points, t1.points));
            adapter.notifyDataSetChanged();
        });
    }

    static class TeamModel {
        String name;
        int points;

        public TeamModel(String name, int points) {
            this.name = name;
            this.points = points;
        }
    }

    static class WinnersAdapter extends RecyclerView.Adapter<WinnersAdapter.TeamViewHolder> {

        private final List<TeamModel> teams;

        public WinnersAdapter(List<TeamModel> teams) {
            this.teams = teams;
        }

        @NonNull
        @Override
        public TeamViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_team_score, parent, false);
            return new TeamViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull TeamViewHolder holder, int position) {
            TeamModel team = teams.get(position);
            holder.nameText.setText(team.name);
            holder.pointsText.setText("Points: " + team.points);

            if (team.points >= 20) {
                holder.itemView.setBackgroundColor(Color.parseColor("#DFFFD6")); // light green
            } else {
                holder.itemView.setBackgroundColor(Color.parseColor("#FFE5E5")); // light red
            }
        }

        @Override
        public int getItemCount() {
            return teams.size();
        }

        static class TeamViewHolder extends RecyclerView.ViewHolder {
            TextView nameText, pointsText;

            public TeamViewHolder(@NonNull View itemView) {
                super(itemView);
                nameText = itemView.findViewById(R.id.teamNameText);
                pointsText = itemView.findViewById(R.id.teamPointsText);
            }
        }
    }
}