package com.nooraabumakhada.youtubevideosearch;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.AsyncTask;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.nooraabumakhada.youtubevideosearch.adapter.VideoAdapter;
import com.nooraabumakhada.youtubevideosearch.network.YouTubeNetworkUtils;

import java.lang.ref.WeakReference;

public class MainActivity extends AppCompatActivity {

    private EditText etSearchQuery;
    private Button btnSearch;
    private Spinner spinnerSort;
    private Spinner spinnerDuration;
    private ProgressBar progressBar;
    private TextView tvStatusMessage;
    private RecyclerView rvVideos;
    private VideoAdapter videoAdapter;

    private String[] sortValues;
    private String[] durationValues;
    private String lastSearchedQuery = "";
    private boolean spinnersInitialized = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        initViews();
        setupSpinners();
        setupRecyclerView();
        setupSearchListeners();
    }

    private void initViews() {
        etSearchQuery = findViewById(R.id.etSearchQuery);
        btnSearch = findViewById(R.id.btnSearch);
        spinnerSort = findViewById(R.id.spinnerSort);
        spinnerDuration = findViewById(R.id.spinnerDuration);
        progressBar = findViewById(R.id.progressBar);
        tvStatusMessage = findViewById(R.id.tvStatusMessage);
        rvVideos = findViewById(R.id.rvVideos);
    }

    private void setupSpinners() {
        sortValues = getResources().getStringArray(R.array.sort_options_values);
        durationValues = getResources().getStringArray(R.array.duration_options_values);

        ArrayAdapter<CharSequence> sortAdapter = ArrayAdapter.createFromResource(
                this,
                R.array.sort_options_labels,
                android.R.layout.simple_spinner_item
        );
        sortAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerSort.setAdapter(sortAdapter);

        ArrayAdapter<CharSequence> durationAdapter = ArrayAdapter.createFromResource(
                this,
                R.array.duration_options_labels,
                android.R.layout.simple_spinner_item
        );
        durationAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerDuration.setAdapter(durationAdapter);

        AdapterView.OnItemSelectedListener filterListener = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (!spinnersInitialized) {
                    spinnersInitialized = true;
                    return;
                }
                if (!lastSearchedQuery.isEmpty()) {
                    triggerSearch(lastSearchedQuery);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        };

        spinnerSort.setOnItemSelectedListener(filterListener);
        spinnerDuration.setOnItemSelectedListener(filterListener);
    }

    private void setupRecyclerView() {
        videoAdapter = new VideoAdapter();
        rvVideos.setLayoutManager(new LinearLayoutManager(this));
        rvVideos.setAdapter(videoAdapter);
    }

    private void setupSearchListeners() {
        btnSearch.setOnClickListener(v -> {
            hideKeyboard(v);
            String query = etSearchQuery.getText().toString().trim();
            triggerSearch(query);
        });

        etSearchQuery.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                hideKeyboard(v);
                String query = etSearchQuery.getText().toString().trim();
                triggerSearch(query);
                return true;
            }
            return false;
        });
    }

    private void triggerSearch(String query) {
        if (query.isEmpty()) {
            videoAdapter.clearVideos();
            showStatusMessage(getString(R.string.err_empty_query));
            return;
        }

        if (!isNetworkConnected()) {
            videoAdapter.clearVideos();
            showStatusMessage(getString(R.string.err_no_network));
            return;
        }

        lastSearchedQuery = query;
        String selectedOrder = sortValues[spinnerSort.getSelectedItemPosition()];
        String selectedDuration = durationValues[spinnerDuration.getSelectedItemPosition()];

        showLoading();
        new FetchYouTubeVideosTask(this).execute(query, selectedOrder, selectedDuration);
    }

    private boolean isNetworkConnected() {
        ConnectivityManager connMgr = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (connMgr == null) {
            return false;
        }
        NetworkInfo networkInfo = connMgr.getActiveNetworkInfo();
        return networkInfo != null && networkInfo.isConnected();
    }

    private void hideKeyboard(View view) {
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null && view != null) {
            imm.hideSoftInputFromWindow(view.getWindowToken(), InputMethodManager.HIDE_NOT_ALWAYS);
        }
    }

    private void showLoading() {
        progressBar.setVisibility(View.VISIBLE);
        tvStatusMessage.setVisibility(View.GONE);
        rvVideos.setVisibility(View.GONE);
    }

    private void showStatusMessage(String message) {
        progressBar.setVisibility(View.GONE);
        rvVideos.setVisibility(View.GONE);
        tvStatusMessage.setText(message);
        tvStatusMessage.setVisibility(View.VISIBLE);
    }

    private void showResults(YouTubeNetworkUtils.SearchResult result) {
        progressBar.setVisibility(View.GONE);

        if (result == null) {
            videoAdapter.clearVideos();
            showStatusMessage(getString(R.string.err_network_fail));
            return;
        }

        switch (result.status) {
            case SUCCESS:
                tvStatusMessage.setVisibility(View.GONE);
                rvVideos.setVisibility(View.VISIBLE);
                videoAdapter.setVideos(result.videos);
                break;

            case NO_RESULTS:
                videoAdapter.clearVideos();
                showStatusMessage(getString(R.string.err_no_results));
                break;

            case INVALID_API_KEY:
                videoAdapter.clearVideos();
                showStatusMessage(getString(R.string.err_api_key));
                break;

            case NETWORK_ERROR:
            default:
                videoAdapter.clearVideos();
                showStatusMessage(getString(R.string.err_network_fail));
                break;
        }
    }

    private static class FetchYouTubeVideosTask
            extends AsyncTask<String, Void, YouTubeNetworkUtils.SearchResult> {

        private final WeakReference<MainActivity> activityRef;

        FetchYouTubeVideosTask(MainActivity activity) {
            this.activityRef = new WeakReference<>(activity);
        }

        @Override
        protected YouTubeNetworkUtils.SearchResult doInBackground(String... params) {
            String query = params[0];
            String orderBy = params.length > 1 ? params[1] : "relevance";
            String duration = params.length > 2 ? params[2] : "any";
            return YouTubeNetworkUtils.searchVideos(query, orderBy, duration);
        }

        @Override
        protected void onPostExecute(YouTubeNetworkUtils.SearchResult result) {
            super.onPostExecute(result);
            MainActivity activity = activityRef.get();
            if (activity != null && !activity.isFinishing()) {
                activity.showResults(result);
            }
        }
    }
}