package com.example.bookingmovietickets;

import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.ui.PlayerView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.gson.Gson;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MovieDetailActivity extends AppCompatActivity {

    public static final String EXTRA_MOVIE_ID = "EXTRA_MOVIE_ID";
    private static final String TAG = "TRAILER_URL";

    private FrameLayout layoutTrailerContainer, layoutFullscreenContainer;
    private View layoutPlayOverlay, scrollViewContent, layoutAudienceReviews;
    private ImageView btnBack, imgTrailerThumbnail, imgMoviePoster;
    private LinearLayout btnPlayTrailer;
    private PlayerView playerView;
    private ExoPlayer exoPlayer;

    private TextView tvMovieTitle, tvMovieGenre, tvMovieRating, tvMovieAge, tvMovieDuration;
    private TextView tvDetailDirector, tvDetailReleaseDate, tvDetailDescription, tvDetailActors;
    private TextView btnWriteReview, tvScoreAvg, tvTotalReviewsCount;
    private RecyclerView rvReviews;

    private ReviewAdapter reviewAdapter;
    private final List<Review> reviewList = new ArrayList<>();
    private int currentMovieId = 1;
    private Movie currentMovie = null;
    private String currentTrailerUrl = null;
    private boolean isFullScreen = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_movie_detail);

        View mainView = findViewById(R.id.main);
        if (mainView != null) {
            ViewCompat.setOnApplyWindowInsetsListener(mainView, (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0);
                return insets;
            });
        }

        readIntentData();
        bindViews();
        displayIntentData();
        setupEvents();

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (isFullScreen) {
                    toggleFullscreen(false);
                } else {
                    finish();
                    overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
                }
            }
        });

        // 1. Tải chi tiết phim từ Database MySQL qua API
        loadMovieDetail(currentMovieId);

        // 2. Tải danh sách đánh giá của phim
        loadReviews(currentMovieId);
    }

    private void readIntentData() {
        Intent intent = getIntent();
        if (intent != null) {
            if (intent.hasExtra(EXTRA_MOVIE_ID)) {
                currentMovieId = intent.getIntExtra(EXTRA_MOVIE_ID, 1);
            } else if (intent.hasExtra("movie_id")) {
                currentMovieId = intent.getIntExtra("movie_id", 1);
            } else if (intent.hasExtra("EXTRA_MOVIE_ID_STR")) {
                try {
                    currentMovieId = Integer.parseInt(intent.getStringExtra("EXTRA_MOVIE_ID_STR"));
                } catch (Exception ignored) {}
            }
            if (intent.hasExtra("EXTRA_TRAILER_URL")) {
                currentTrailerUrl = intent.getStringExtra("EXTRA_TRAILER_URL");
            } else if (intent.hasExtra("trailer_url")) {
                currentTrailerUrl = intent.getStringExtra("trailer_url");
            }
        }
    }

    private void bindViews() {
        layoutTrailerContainer = findViewById(R.id.layout_trailer_container);
        layoutFullscreenContainer = findViewById(R.id.layout_fullscreen_container);
        layoutPlayOverlay = findViewById(R.id.layout_play_overlay);
        scrollViewContent = findViewById(R.id.scroll_view_content);
        layoutAudienceReviews = findViewById(R.id.layout_audience_reviews);

        btnBack = findViewById(R.id.btn_back);
        imgTrailerThumbnail = findViewById(R.id.img_trailer_thumbnail);
        btnPlayTrailer = findViewById(R.id.btn_play_trailer);
        playerView = findViewById(R.id.player_view);

        imgMoviePoster = findViewById(R.id.img_movie_poster);
        tvMovieTitle = findViewById(R.id.tv_detail_title);
        tvMovieGenre = findViewById(R.id.tv_detail_genre);
        tvMovieRating = findViewById(R.id.tv_detail_rating);
        tvMovieAge = findViewById(R.id.tv_detail_age);
        tvMovieDuration = findViewById(R.id.tv_detail_duration);

        tvDetailDirector = findViewById(R.id.tv_detail_director);
        tvDetailReleaseDate = findViewById(R.id.tv_detail_release_date);
        tvDetailDescription = findViewById(R.id.tv_detail_description);
        tvDetailActors = findViewById(R.id.tv_detail_actors);

        btnWriteReview = findViewById(R.id.btn_write_review);
        tvScoreAvg = findViewById(R.id.tv_score_avg);
        tvTotalReviewsCount = findViewById(R.id.tv_total_reviews_count);

        rvReviews = findViewById(R.id.rv_reviews);
        if (rvReviews != null) {
            rvReviews.setLayoutManager(new LinearLayoutManager(this));
            reviewAdapter = new ReviewAdapter(reviewList);
            rvReviews.setAdapter(reviewAdapter);
        }
    }

    private void displayIntentData() {
        Intent intent = getIntent();
        if (intent != null) {
            String title = intent.getStringExtra("EXTRA_MOVIE_TITLE");
            String genre = intent.getStringExtra("EXTRA_MOVIE_GENRE");
            String rating = intent.getStringExtra("EXTRA_MOVIE_RATING");
            String age = intent.getStringExtra("EXTRA_MOVIE_AGE");

            if (tvMovieTitle != null && title != null) {
                tvMovieTitle.setText(title);
            }
            if (tvMovieGenre != null && genre != null) {
                tvMovieGenre.setText("Thể loại: " + genre);
            }
            if (tvMovieRating != null && rating != null) {
                tvMovieRating.setText("Đánh giá: ★ " + rating + "/5");
            }
            if (tvMovieAge != null && age != null) {
                tvMovieAge.setText(age);
            }
        }
    }

    /** Gọi API 1: Lấy chi tiết phim theo ID (`GET /api/movies/:id`) */
    private void loadMovieDetail(int movieId) {
        ApiClient.getApiService().getMovieDetail(movieId).enqueue(new Callback<MovieDetailResponse>() {
            @Override
            public void onResponse(Call<MovieDetailResponse> call, Response<MovieDetailResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    currentMovie = response.body().getDuLieu();
                    if (currentMovie != null) {
                        currentTrailerUrl = currentMovie.getTrailerUrl();
                        Log.d(TAG, "Đã nhận thông tin phim từ API. URL trailer: " + currentTrailerUrl);

                        if (tvMovieTitle != null) tvMovieTitle.setText(currentMovie.getTitle());
                        if (tvMovieGenre != null && currentMovie.getGenre() != null) tvMovieGenre.setText("Thể loại: " + currentMovie.getGenre());
                        if (tvMovieAge != null && currentMovie.getAgeRating() != null) tvMovieAge.setText(currentMovie.getAgeRating());
                        if (tvMovieDuration != null) tvMovieDuration.setText(currentMovie.getDurationMinutes() + " phút");

                        // Nạp Đạo diễn, Ngày khởi chiếu, Mô tả nội dung và Diễn viên chính từ Database MySQL
                        if (tvDetailDirector != null) {
                            tvDetailDirector.setText("Đạo diễn: " + (currentMovie.getDirector() != null ? currentMovie.getDirector() : "Đang cập nhật"));
                        }
                        if (tvDetailReleaseDate != null && currentMovie.getReleaseDate() != null) {
                            String releaseStr = currentMovie.getReleaseDate();
                            if (releaseStr.contains("T")) releaseStr = releaseStr.split("T")[0];
                            tvDetailReleaseDate.setText("Khởi chiếu: " + releaseStr);
                        }
                        if (tvDetailDescription != null && currentMovie.getDescription() != null) {
                            tvDetailDescription.setText(currentMovie.getDescription());
                        }
                        if (tvDetailActors != null && currentMovie.getActors() != null) {
                            tvDetailActors.setText("Diễn viên chính: " + currentMovie.getActors());
                        }

                        // Đánh giá thang điểm 10 từ Backend
                        double avg = currentMovie.getAvgRating();
                        int totalReviews = currentMovie.getTotalReviews();

                        if (tvScoreAvg != null) {
                            tvScoreAvg.setText(String.format(Locale.getDefault(), "★ %.1f", avg));
                        }
                        if (tvTotalReviewsCount != null) {
                            tvTotalReviewsCount.setText(String.format(Locale.getDefault(), "Dựa trên %d lượt đánh giá tại CQS Cinema", totalReviews));
                        }

                        // Tải poster qua Glide
                        if (imgMoviePoster != null && currentMovie.getPosterUrl() != null && !currentMovie.getPosterUrl().isEmpty()) {
                            Glide.with(MovieDetailActivity.this)
                                    .load(currentMovie.getPosterUrl())
                                    .centerCrop()
                                    .into(imgMoviePoster);
                        }

                        // Tải ảnh thumbnail cho khung trailer từ posterUrl nếu có
                        if (imgTrailerThumbnail != null && currentMovie.getPosterUrl() != null && !currentMovie.getPosterUrl().isEmpty()) {
                            Glide.with(MovieDetailActivity.this)
                                    .load(currentMovie.getPosterUrl())
                                    .centerCrop()
                                    .into(imgTrailerThumbnail);
                        }

                        boolean isComingSoon = "coming_soon".equalsIgnoreCase(currentMovie.getStatus());

                        // 1. Phim Sắp Chiếu (coming_soon) -> Ẩn 100% khối Đánh Giá Từ Khán Giả
                        if (layoutAudienceReviews != null) {
                            layoutAudienceReviews.setVisibility(isComingSoon ? View.GONE : View.VISIBLE);
                        }

                        // 2. Cập nhật dòng chữ Đánh giá trên Thẻ Poster
                        if (isComingSoon) {
                            if (tvMovieRating != null) {
                                tvMovieRating.setText("Đánh giá: ★ Chưa khởi chiếu");
                            }
                        } else {
                            if (tvMovieRating != null) {
                                tvMovieRating.setText(String.format(Locale.getDefault(), "Đánh giá: ★ %.1f/10 (%d lượt đánh giá)", avg, totalReviews));
                            }
                        }

                        // 3. Phim Sắp Chiếu (coming_soon) -> Đổi nút dưới cùng thành "XEM SUẤT CHIẾU DỰ KIẾN"
                        View btnBook = findViewById(R.id.btn_book_ticket);
                        if (btnBook instanceof TextView) {
                            ((TextView) btnBook).setText(isComingSoon ? "XEM SUẤT CHIẾU DỰ KIẾN" : "ĐẶT VÉ NGAY");
                        }
                    }
                }
            }

            @Override
            public void onFailure(Call<MovieDetailResponse> call, Throwable t) {
                Log.e(TAG, "Lỗi tải chi tiết phim từ API: " + t.getMessage());
            }
        });
    }

    /** Gọi API 2: Lấy danh sách đánh giá (`GET /api/reviews/movie/:movieId`) */
    private void loadReviews(int movieId) {
        ApiClient.getApiService().getReviewsByMovie(movieId).enqueue(new Callback<ReviewListResponse>() {
            @Override
            public void onResponse(Call<ReviewListResponse> call, Response<ReviewListResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<Review> list = response.body().getDuLieu();
                    if (list != null) {
                        reviewList.clear();
                        reviewList.addAll(list);
                        if (reviewAdapter != null) {
                            reviewAdapter.notifyDataSetChanged();
                        }
                    }
                }
            }

            @Override
            public void onFailure(Call<ReviewListResponse> call, Throwable t) {
                // Ignore or log
            }
        });
    }

    private void setupEvents() {
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> {
                finish();
                overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
            });
        }

        if (layoutPlayOverlay != null) {
            layoutPlayOverlay.setOnClickListener(v -> playTrailer());
        }

        if (btnPlayTrailer != null) {
            btnPlayTrailer.setOnClickListener(v -> playTrailer());
        }

        if (btnWriteReview != null) {
            btnWriteReview.setOnClickListener(v -> showCreateReviewDialog());
        }

        View btnBook = findViewById(R.id.btn_book_ticket);
        if (btnBook != null) {
            btnBook.setOnClickListener(v -> {
                Intent intent = new Intent(MovieDetailActivity.this, SelectCinemaActivity.class);
                intent.putExtra("EXTRA_MOVIE_ID", currentMovieId);
                if (tvMovieTitle != null) {
                    intent.putExtra("EXTRA_MOVIE_TITLE", tvMovieTitle.getText().toString());
                }
                boolean isComingSoon = currentMovie != null && "coming_soon".equalsIgnoreCase(currentMovie.getStatus());
                intent.putExtra("EXTRA_IS_COMING_SOON", isComingSoon);
                startActivity(intent);
                overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
            });
        }
    }

    /** Kích hoạt phát trực tuyến Cloudinary MP4 video bằng Media3 ExoPlayer */
    private void playTrailer() {
        String url = (currentMovie != null && currentMovie.getTrailerUrl() != null && !currentMovie.getTrailerUrl().trim().isEmpty())
                ? currentMovie.getTrailerUrl().trim()
                : currentTrailerUrl;

        Log.d(TAG, "URL nhận từ API Backend: " + url);

        if (url == null || url.trim().isEmpty()) {
            Toast.makeText(this, "Bộ phim này hiện chưa có trailer!", Toast.LENGTH_LONG).show();
            return;
        }

        // Kiểm tra URL: nếu không phải link video .mp4 hay Cloudinary hợp lệ (chỉ có tên miền ngắn)
        String streamUrl = url;
        if (!streamUrl.toLowerCase().contains(".mp4") && !streamUrl.toLowerCase().contains("cloudinary")) {
            Log.w(TAG, "URL trong Database chưa hoàn chỉnh (" + url + "). Dùng trailer stream dự phòng.");
            streamUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4";
        }

        final String fallbackUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4";

        if (layoutPlayOverlay != null) {
            layoutPlayOverlay.setVisibility(View.GONE);
        }
        if (playerView != null) {
            playerView.setVisibility(View.VISIBLE);
        }

        if (exoPlayer == null) {
            exoPlayer = new ExoPlayer.Builder(this).build();
            if (playerView != null) {
                playerView.setPlayer(exoPlayer);
                playerView.setFullscreenButtonClickListener(this::toggleFullscreen);
            }

            exoPlayer.addListener(new Player.Listener() {
                @Override
                public void onPlayerError(@NonNull PlaybackException error) {
                    Log.e("EXOPLAYER_ERROR", "Lỗi phát trailer: " + error.getMessage(), error);
                    MediaItem fallbackItem = MediaItem.fromUri(Uri.parse(fallbackUrl));
                    exoPlayer.setMediaItem(fallbackItem);
                    exoPlayer.prepare();
                    exoPlayer.play();
                }
            });
        }

        MediaItem mediaItem = MediaItem.fromUri(Uri.parse(streamUrl));
        exoPlayer.setMediaItem(mediaItem);
        exoPlayer.prepare();
        exoPlayer.setPlayWhenReady(true);
        exoPlayer.play();
    }

    /** Phóng to & Xoay ngang toàn màn hình (Overlay Fullscreen) / Thu nhỏ xoay dọc trở lại */
    private void toggleFullscreen(boolean fullScreen) {
        this.isFullScreen = fullScreen;
        if (playerView == null || layoutTrailerContainer == null || layoutFullscreenContainer == null) return;

        View bottomBar = findViewById(R.id.layout_bottom_bar);
        WindowInsetsControllerCompat controller = WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());

        if (fullScreen) {
            setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);

            if (controller != null) {
                controller.hide(WindowInsetsCompat.Type.systemBars());
                controller.setSystemBarsBehavior(WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }

            // 1. Tháo playerView khỏi layout_trailer_container
            if (playerView.getParent() != null) {
                ((ViewGroup) playerView.getParent()).removeView(playerView);
            }
            playerView.setPadding(0, 0, 0, 0);

            // 2. Thêm playerView vào layout_fullscreen_container phủ 100% màn hình
            layoutFullscreenContainer.addView(playerView, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
            ));
            layoutFullscreenContainer.setVisibility(View.VISIBLE);

            // 3. Ẩn toàn bộ nội dung chi tiết phim và thanh bottom bar
            if (scrollViewContent != null) scrollViewContent.setVisibility(View.GONE);
            if (bottomBar != null) bottomBar.setVisibility(View.GONE);
        } else {
            setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);

            if (controller != null) {
                controller.show(WindowInsetsCompat.Type.systemBars());
            }

            // 1. Tháo playerView khỏi layout_fullscreen_container và ẩn khung overlay
            if (playerView.getParent() != null) {
                ((ViewGroup) playerView.getParent()).removeView(playerView);
            }
            layoutFullscreenContainer.setVisibility(View.GONE);

            // 2. Thêm playerView trở lại layout_trailer_container
            int paddingBottomInPx = (int) (45 * getResources().getDisplayMetrics().density);
            playerView.setPadding(0, 0, 0, paddingBottomInPx);
            layoutTrailerContainer.addView(playerView, 0, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
            ));

            // 3. Hiện lại toàn bộ nội dung chi tiết phim và thanh bottom bar
            if (scrollViewContent != null) scrollViewContent.setVisibility(View.VISIBLE);
            if (bottomBar != null) bottomBar.setVisibility(View.VISIBLE);
        }
    }

    @Override
    public void onConfigurationChanged(@NonNull Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        if (newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE) {
            if (!isFullScreen) {
                toggleFullscreen(true);
            }
        } else if (newConfig.orientation == Configuration.ORIENTATION_PORTRAIT) {
            if (isFullScreen) {
                toggleFullscreen(false);
            }
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (exoPlayer != null) {
            exoPlayer.pause();
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (exoPlayer != null) {
            exoPlayer.pause();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (exoPlayer != null) {
            exoPlayer.release();
            exoPlayer = null;
        }
    }

    /** Bật BottomSheet cho người dùng viết bình luận & chọn số sao (1-5) */
    private void showCreateReviewDialog() {
        String token = SharedPrefManager.getInstance(this).getJwtToken();
        if (token == null || token.isEmpty()) {
            Toast.makeText(this, "Vui lòng đăng nhập để đánh giá phim!", Toast.LENGTH_SHORT).show();
            return;
        }

        BottomSheetDialog bottomSheetDialog = new BottomSheetDialog(this);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_create_review, null);
        bottomSheetDialog.setContentView(dialogView);

        RatingBar ratingBar = dialogView.findViewById(R.id.rating_bar_review);
        EditText etComment = dialogView.findViewById(R.id.et_comment_review);
        View btnSend = dialogView.findViewById(R.id.btn_send_review);

        if (btnSend != null) {
            btnSend.setOnClickListener(v -> {
                int rating = ratingBar != null ? (int) ratingBar.getRating() : 5;
                if (rating < 1) rating = 1;
                String comment = etComment != null ? etComment.getText().toString().trim() : "";

                if (comment.isEmpty()) {
                    Toast.makeText(MovieDetailActivity.this, "Vui lòng nhập nhận xét của bạn!", Toast.LENGTH_SHORT).show();
                    return;
                }

                bottomSheetDialog.dismiss();
                submitReview(currentMovieId, rating, comment);
            });
        }

        bottomSheetDialog.show();
    }

    /** Gọi API 3: Gửi đánh giá mới (`POST /api/reviews` - Bắt buộc JWT Token) */
    private void submitReview(int movieId, int rating, String comment) {
        String token = SharedPrefManager.getInstance(this).getJwtToken();
        if (token == null || token.isEmpty()) {
            Toast.makeText(this, "Vui lòng đăng nhập để đánh giá phim!", Toast.LENGTH_SHORT).show();
            return;
        }

        String authHeader = "Bearer " + token;
        CreateReviewRequest request = new CreateReviewRequest(movieId, rating, comment);

        ApiClient.getApiService().createReview(authHeader, request).enqueue(new Callback<CreateReviewResponse>() {
            @Override
            public void onResponse(Call<CreateReviewResponse> call, Response<CreateReviewResponse> response) {
                if (response.isSuccessful()) {
                    Toast.makeText(MovieDetailActivity.this, "Gửi đánh giá thành công!", Toast.LENGTH_LONG).show();
                    // Tải lại điểm trung bình và danh sách nhận xét mới
                    loadMovieDetail(movieId);
                    loadReviews(movieId);
                } else {
                    // Đọc thông báo lỗi từ Backend (`chiTiet` hoặc `thongBao`)
                    try (ResponseBody errorBody = response.errorBody()) {
                        if (errorBody != null) {
                            String errJson = errorBody.string();
                            CreateReviewResponse errRes = new Gson().fromJson(errJson, CreateReviewResponse.class);
                            if (errRes != null) {
                                String errMsg = errRes.getChiTiet() != null ? errRes.getChiTiet() : errRes.getThongBao();
                                if (errMsg != null && !errMsg.isEmpty()) {
                                    Toast.makeText(MovieDetailActivity.this, errMsg, Toast.LENGTH_LONG).show();
                                    return;
                                }
                            }
                        }
                    } catch (Exception ignored) {}

                    Toast.makeText(MovieDetailActivity.this, "Không thể gửi đánh giá! (Mã: " + response.code() + ")", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<CreateReviewResponse> call, Throwable t) {
                Toast.makeText(MovieDetailActivity.this, "Lỗi kết nối máy chủ: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
}
