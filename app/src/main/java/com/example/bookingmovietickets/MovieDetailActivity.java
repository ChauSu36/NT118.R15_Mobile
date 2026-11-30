package com.example.bookingmovietickets;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.MediaController;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.VideoView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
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

    private ImageView btnBack, btnFavorite, imgTrailerThumbnail, imgMoviePoster;
    private LinearLayout btnPlayTrailer;
    private VideoView videoViewTrailer;
    private TextView tvMovieTitle, tvMovieGenre, tvMovieRating, tvMovieAge, tvMovieDuration;
    private TextView tvDetailDirector, tvDetailReleaseDate, tvDetailDescription, tvDetailActors;
    private TextView btnWriteReview, tvScoreAvg, tvTotalReviewsCount;
    private RecyclerView rvReviews;

    private ReviewAdapter reviewAdapter;
    private final List<Review> reviewList = new ArrayList<>();
    private int currentMovieId = 1;

    private static final String SAMPLE_TRAILER_URL = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4";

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
        }
    }

    private void bindViews() {
        btnBack = findViewById(R.id.btn_back);
        btnFavorite = findViewById(R.id.btn_favorite);
        imgTrailerThumbnail = findViewById(R.id.img_trailer_thumbnail);
        btnPlayTrailer = findViewById(R.id.btn_play_trailer);
        videoViewTrailer = findViewById(R.id.video_view_trailer);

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
                    Movie movie = response.body().getDuLieu();
                    if (movie != null) {
                        if (tvMovieTitle != null) tvMovieTitle.setText(movie.getTitle());
                        if (tvMovieGenre != null && movie.getGenre() != null) tvMovieGenre.setText("Thể loại: " + movie.getGenre());
                        if (tvMovieAge != null && movie.getAgeRating() != null) tvMovieAge.setText(movie.getAgeRating());
                        if (tvMovieDuration != null) tvMovieDuration.setText(movie.getDurationMinutes() + " phút");

                        // Nạp Đạo diễn, Ngày khởi chiếu, Mô tả nội dung và Diễn viên chính từ Database MySQL
                        if (tvDetailDirector != null) {
                            tvDetailDirector.setText("Đạo diễn: " + (movie.getDirector() != null ? movie.getDirector() : "Đang cập nhật"));
                        }
                        if (tvDetailReleaseDate != null && movie.getReleaseDate() != null) {
                            String releaseStr = movie.getReleaseDate();
                            if (releaseStr.contains("T")) releaseStr = releaseStr.split("T")[0];
                            tvDetailReleaseDate.setText("Khởi chiếu: " + releaseStr);
                        }
                        if (tvDetailDescription != null && movie.getDescription() != null) {
                            tvDetailDescription.setText(movie.getDescription());
                        }
                        if (tvDetailActors != null && movie.getActors() != null) {
                            tvDetailActors.setText("Diễn viên chính: " + movie.getActors());
                        }

                        // Đánh giá thang điểm 10 từ Backend
                        double avg = movie.getAvgRating();
                        int totalReviews = movie.getTotalReviews();

                        if (tvScoreAvg != null) {
                            tvScoreAvg.setText(String.format(Locale.getDefault(), "★ %.1f", avg));
                        }
                        if (tvMovieRating != null) {
                            tvMovieRating.setText(String.format(Locale.getDefault(), "Đánh giá: ★ %.1f/10 (%d lượt đánh giá)", avg, totalReviews));
                        }
                        if (tvTotalReviewsCount != null) {
                            tvTotalReviewsCount.setText(String.format(Locale.getDefault(), "Dựa trên %d lượt đánh giá tại CQS Cinema", totalReviews));
                        }

                        // Tải poster qua Glide
                        if (imgMoviePoster != null && movie.getPosterUrl() != null && !movie.getPosterUrl().isEmpty()) {
                            Glide.with(MovieDetailActivity.this)
                                    .load(movie.getPosterUrl())
                                    .centerCrop()
                                    .into(imgMoviePoster);
                        }
                    }
                }
            }

            @Override
            public void onFailure(Call<MovieDetailResponse> call, Throwable t) {
                // Ignore or log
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

        if (btnPlayTrailer != null) {
            btnPlayTrailer.setOnClickListener(v -> playTrailer());
        }

        if (btnFavorite != null) {
            btnFavorite.setOnClickListener(v ->
                    Toast.makeText(this, "Đã thêm vào danh sách yêu thích", Toast.LENGTH_SHORT).show());
        }

        if (btnWriteReview != null) {
            btnWriteReview.setOnClickListener(v -> showCreateReviewDialog());
        }

        View btnBook = findViewById(R.id.btn_book_ticket);
        if (btnBook != null) {
            btnBook.setOnClickListener(v -> {
                Intent intent = new Intent(MovieDetailActivity.this, SelectCinemaActivity.class);
                if (tvMovieTitle != null) {
                    intent.putExtra("EXTRA_MOVIE_TITLE", tvMovieTitle.getText().toString());
                }
                startActivity(intent);
                overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
            });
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

    private void playTrailer() {
        if (videoViewTrailer == null) return;

        if (btnPlayTrailer != null) btnPlayTrailer.setVisibility(View.GONE);
        if (imgTrailerThumbnail != null) imgTrailerThumbnail.setVisibility(View.GONE);
        videoViewTrailer.setVisibility(View.VISIBLE);

        Uri videoUri = Uri.parse(SAMPLE_TRAILER_URL);
        videoViewTrailer.setVideoURI(videoUri);

        MediaController mediaController = new MediaController(this);
        mediaController.setAnchorView(videoViewTrailer);
        videoViewTrailer.setMediaController(mediaController);

        videoViewTrailer.setOnPreparedListener(mp -> videoViewTrailer.start());
        videoViewTrailer.setOnCompletionListener(mp -> {
            videoViewTrailer.setVisibility(View.GONE);
            if (btnPlayTrailer != null) btnPlayTrailer.setVisibility(View.VISIBLE);
            if (imgTrailerThumbnail != null) imgTrailerThumbnail.setVisibility(View.VISIBLE);
        });
    }
}
