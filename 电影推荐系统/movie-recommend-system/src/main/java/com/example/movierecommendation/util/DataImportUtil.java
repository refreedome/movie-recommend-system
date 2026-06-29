package com.example.movierecommendation.util;

import com.example.movierecommendation.model.Movie;
import com.example.movierecommendation.model.Rating;
import com.example.movierecommendation.repository.MovieRepository;
import com.example.movierecommendation.repository.RatingRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import com.example.movierecommendation.model.Movie;
import org.springframework.data.domain.PageRequest;

@Component
public class DataImportUtil {

    @Autowired
    private MovieRepository movieRepository;

    @Autowired
    private RatingRepository ratingRepository;

    private static final String DATASET_PATH = "d:/电影推荐系统-迁移包/ml-32m/";

    private static final int MAX_MOVIES = 5000;
    private static final int MAX_RATINGS = 50000;
    private static final int BATCH_SIZE = 2000;

    // OMDB API
    private static final String OMDB_API_KEY = "cc4187e4";
    private static final String OMDB_BASE_URL = "http://www.omdbapi.com/";

    // TMDB API
    private static final String TMDB_API_KEY = "t0fFKjoiP3hV0cap";
    private static final String TMDB_BASE_URL = "https://api.themoviedb.org/3/";
    private static final String TMDB_IMAGE_BASE = "https://image.tmdb.org/t/p/w500";

    private Map<Long, String> loadImdbIds() throws IOException {
        Map<Long, String> imdbMap = new HashMap<>();
        String linksFile = DATASET_PATH + "links.csv";
        BufferedReader reader = new BufferedReader(new FileReader(linksFile));
        String line;
        reader.readLine();
        while ((line = reader.readLine()) != null) {
            String[] parts = parseCsvLine(line);
            if (parts.length >= 2) {
                try {
                    Long movieId = Long.parseLong(parts[0]);
                    String imdbId = parts[1].trim();
                    if (!imdbId.isEmpty()) {
                        if (!imdbId.startsWith("tt")) imdbId = "tt" + imdbId;
                        imdbMap.put(movieId, imdbId);
                    }
                } catch (NumberFormatException ignored) {}
            }
        }
        reader.close();
        System.out.println("Loaded " + imdbMap.size() + " IMDB IDs");
        return imdbMap;
    }

    private Map<Long, Integer> loadTmdbIds() throws IOException {
        Map<Long, Integer> tmdbMap = new HashMap<>();
        String linksFile = DATASET_PATH + "links.csv";
        BufferedReader reader = new BufferedReader(new FileReader(linksFile));
        String line;
        reader.readLine();
        while ((line = reader.readLine()) != null) {
            String[] parts = parseCsvLine(line);
            if (parts.length >= 3) {
                try {
                    Long movieId = Long.parseLong(parts[0]);
                    String tmdbIdStr = parts[2].trim();
                    if (!tmdbIdStr.isEmpty()) {
                        int tmdbId = Integer.parseInt(tmdbIdStr);
                        tmdbMap.put(movieId, tmdbId);
                    }
                } catch (NumberFormatException ignored) {}
            }
        }
        reader.close();
        System.out.println("Loaded " + tmdbMap.size() + " TMDB IDs");
        return tmdbMap;
    }

    public void importMovies() throws IOException {
        Map<Long, String> imdbMap = loadImdbIds();
        String moviesFile = DATASET_PATH + "movies.csv";
        BufferedReader reader = new BufferedReader(new FileReader(moviesFile));
        String line;
        reader.readLine();
        List<Movie> movies = new ArrayList<>();
        int count = 0;
        while ((line = reader.readLine()) != null && count < MAX_MOVIES) {
            String[] parts = parseCsvLine(line);
            if (parts.length >= 3) {
                StringBuilder titleBuilder = new StringBuilder();
                int i = 1;
                while (i < parts.length - 1) {
                    titleBuilder.append(parts[i]);
                    if (i < parts.length - 2) titleBuilder.append(",");
                    i++;
                }
                Long movieId = Long.parseLong(parts[0]);
                String title = titleBuilder.toString().replace("\"", "");
                String genres = parts[parts.length - 1].replace("\"", "");
                String releaseDate = "";
                int yearStart = title.lastIndexOf("(");
                int yearEnd = title.lastIndexOf(")");
                if (yearStart != -1 && yearEnd != -1 && yearEnd > yearStart) {
                    String yearStr = title.substring(yearStart + 1, yearEnd);
                    if (yearStr.matches("\\d{4}")) releaseDate = yearStr + "-01-01";
                }
                String poster = buildPlaceholderPosterUrl(movieId);
                Movie movie = new Movie();
                movie.setId(movieId);
                movie.setTitle(title);
                movie.setOriginalTitle(title);
                movie.setGenres(genres);
                movie.setReleaseDate(releaseDate);
                movie.setDirector("");
                movie.setActors("");
                movie.setDescription(buildDefaultDescription(title, genres));
                movie.setPoster(poster);
                movie.setRating(0.0);
                movie.setRatingCount(0);
                movies.add(movie);
                count++;
                if (count % BATCH_SIZE == 0) {
                    movieRepository.saveAll(movies);
                    movies.clear();
                    System.out.println("Imported " + count + " movies...");
                }
            }
        }
        if (!movies.isEmpty()) movieRepository.saveAll(movies);
        reader.close();
        System.out.println("Movies import done: " + count);
    }

    public void importRatings() throws IOException {
        String ratingsFile = DATASET_PATH + "ratings.csv";
        BufferedReader reader = new BufferedReader(new FileReader(ratingsFile));
        String line;
        reader.readLine();
        List<Rating> ratings = new ArrayList<>();
        int count = 0;
        while ((line = reader.readLine()) != null && count < MAX_RATINGS) {
            String[] parts = parseCsvLine(line);
            if (parts.length >= 4) {
                try {
                    Long userId = Long.parseLong(parts[0]);
                    Long movieId = Long.parseLong(parts[1]);
                    Double ratingValue = Double.parseDouble(parts[2]);
                    Long timestamp = Long.parseLong(parts[3]);
                    Rating rating = new Rating();
                    rating.setUserId(userId);
                    rating.setMovieId(movieId);
                    rating.setRating(ratingValue);
                    rating.setTimestamp(timestamp);
                    ratings.add(rating);
                    count++;
                    if (count % BATCH_SIZE == 0) {
                        ratingRepository.saveAll(ratings);
                        ratings.clear();
                        System.out.println("Imported " + count + " ratings...");
                    }
                } catch (NumberFormatException ignored) {}
            }
        }
        if (!ratings.isEmpty()) ratingRepository.saveAll(ratings);
        reader.close();
        System.out.println("Ratings import done: " + count);
    }

    public void updateMovieRatings() {
        System.out.println("Updating movie ratings...");
        List<Object[]> stats = ratingRepository.getMovieRatingStats();
        if (stats == null || stats.isEmpty()) {
            System.out.println("No rating data, skipping");
            return;
        }
        int updated = 0;
        for (Object[] row : stats) {
            if (row == null || row.length < 3) continue;
            Long movieId = row[0] == null ? null : ((Number) row[0]).longValue();
            if (movieId == null) continue;
            Double avg = row[1] == null ? 0.0 : ((Number) row[1]).doubleValue();
            Integer cnt = row[2] == null ? 0 : ((Number) row[2]).intValue();
            movieRepository.updateRatingStats(movieId, avg, cnt);
            updated++;
            if (updated % 5000 == 0) System.out.println("Updated " + updated + " movies...");
        }
        System.out.println("Movie ratings update done: " + updated);
    }

    public long getMovieCount() {
        return movieRepository.count();
    }

    public void importAllData() throws IOException {
        System.out.println("========== Import All Data ==========");
        long start = System.currentTimeMillis();
        try {
            ratingRepository.deleteAllInBatch();
            movieRepository.deleteAllInBatch();
            System.out.println("Old data cleared");
        } catch (Exception e) {
            System.out.println("Clear old data failed: " + e.getMessage());
        }
        try {
            importMovies();
            importRatings();
            updateMovieRatings();
            long elapsed = (System.currentTimeMillis() - start) / 1000;
            System.out.println("========== Import done in " + elapsed + "s ==========");
        } catch (Exception e) {
            System.out.println("Import error: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private String[] parseCsvLine(String line) {
        List<String> values = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (ch == '"') {
                if (inQuotes && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    cur.append('"');
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (ch == ',' && !inQuotes) {
                values.add(cur.toString());
                cur.setLength(0);
            } else {
                cur.append(ch);
            }
        }
        values.add(cur.toString());
        return values.toArray(new String[0]);
    }

    private String buildPlaceholderPosterUrl(Long movieId) {
        return "https://picsum.photos/seed/movie-" + movieId + "/300/450";
    }

    private String buildDefaultDescription(String title, String genres) {
        return "\u300A" + title + "\u300B\u662F\u4E00\u90E8" + (genres == null ? "" : genres.replace("|", "\u3001")) + "\u9898\u6750\u7535\u5F71\u3002\u672C\u7CFB\u7EDF\u57FA\u4E8E\u7528\u6237\u89C2\u5F71\u884C\u4E3A\u3001\u8BC4\u5206\u8BB0\u5F55\u4E0E\u5174\u8DA3\u6807\u7B7E\u8FDB\u884C\u4E2A\u6027\u5316\u63A8\u8350\u3002";
    }

    // ==================== OMDB Poster Update ====================

    public String updatePostersFromOmdb() throws IOException {
        Map<Long, String> imdbMap = loadImdbIds();
        List<Movie> movies = movieRepository.findHotMovies(PageRequest.of(0, 5000)).getContent();
        int updated = 0, failed = 0, skipped = 0;
        for (Movie movie : movies) {
            String imdbId = imdbMap.get(movie.getId());
            if (imdbId == null || imdbId.isEmpty()) { skipped++; continue; }
            try {
                String json = fetchOmdbMovieJson(imdbId);
                if (json != null) {
                    String posterUrl = extractJsonString(json, "Poster");
                    boolean changed = false;
                    if (posterUrl != null && !posterUrl.isEmpty() && !"N/A".equals(posterUrl)) {
                        movie.setPoster(posterUrl.replace("\\/", "/"));
                        changed = true;
                    }
                    String director = extractJsonString(json, "Director");
                    if (director != null && !"N/A".equals(director) && (movie.getDirector() == null || movie.getDirector().isEmpty())) {
                        movie.setDirector(director); changed = true;
                    }
                    String actors = extractJsonString(json, "Actors");
                    if (actors != null && !"N/A".equals(actors) && (movie.getActors() == null || movie.getActors().isEmpty())) {
                        movie.setActors(actors); changed = true;
                    }
                    String plot = extractJsonString(json, "Plot");
                    if (plot != null && !"N/A".equals(plot) && (movie.getDescription() == null || movie.getDescription().isEmpty() || movie.getDescription().startsWith("\u300A"))) {
                        movie.setDescription(plot); changed = true;
                    }
                    String runtime = extractJsonString(json, "Runtime");
                    if (runtime != null && !"N/A".equals(runtime) && movie.getRuntime() == null) {
                        try { movie.setRuntime(Integer.parseInt(runtime.replaceAll("[^0-9]", ""))); changed = true; } catch (NumberFormatException e2) {}
                    }
                    if (changed) { movieRepository.save(movie); updated++; } else { skipped++; }
                } else { skipped++; }
                Thread.sleep(200);
                if ((updated + skipped + failed) % 100 == 0 && (updated + skipped + failed) > 0) {
                    System.out.println("OMDB: ok=" + updated + " skip=" + skipped + " fail=" + failed);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException("OMDB interrupted");
            } catch (Exception e) {
                failed++;
                if (failed <= 5) System.out.println("OMDB fail movieId=" + movie.getId() + " : " + e.getMessage());
            }
        }
        String result = String.format("OMDB done: ok=%d skip=%d fail=%d total=%d", updated, skipped, failed, movies.size());
        System.out.println(result);
        return result;
    }

    // ==================== TMDB Poster Update ====================

    public String updatePostersFromTmdb() throws IOException {
        Map<Long, Integer> tmdbMap = loadTmdbIds();
        List<Movie> movies = movieRepository.findHotMovies(PageRequest.of(0, 5000)).getContent();
        int updated = 0, skipped = 0, failed = 0;

        for (Movie movie : movies) {
            Integer tmdbId = tmdbMap.get(movie.getId());
            if (tmdbId == null) { skipped++; continue; }

            String cp = movie.getPoster();
            if (cp != null && !cp.isEmpty() && !cp.contains("picsum.photos")) {
                skipped++; continue;
            }

            try {
                String json = fetchTmdbMovieJson(tmdbId);
                if (json != null) {
                    String posterPath = extractJsonString(json, "poster_path");
                    boolean changed = false;

                    if (posterPath != null && !posterPath.isEmpty() && !"null".equals(posterPath)) {
                        movie.setPoster(TMDB_IMAGE_BASE + posterPath);
                        changed = true;
                    }

                    String overview = extractJsonString(json, "overview");
                    if (overview != null && !overview.isEmpty() && !"null".equals(overview)
                            && (movie.getDescription() == null || movie.getDescription().isEmpty()
                                || movie.getDescription().startsWith("\u300A"))) {
                        movie.setDescription(overview);
                        changed = true;
                    }

                    String runtime = extractJsonInt(json, "runtime");
                    if (runtime != null && movie.getRuntime() == null) {
                        movie.setRuntime(Integer.parseInt(runtime));
                        changed = true;
                    }

                    if (changed) { movieRepository.save(movie); updated++; }
                    else { skipped++; }
                } else { skipped++; }

                Thread.sleep(260);
                if ((updated + skipped + failed) % 100 == 0 && (updated + skipped + failed) > 0) {
                    System.out.println("TMDB: ok=" + updated + " skip=" + skipped + " fail=" + failed + " / total=" + movies.size());
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException("TMDB interrupted");
            } catch (Exception e) {
                failed++;
                if (failed <= 5) System.out.println("TMDB fail movieId=" + movie.getId() + " : " + e.getMessage());
            }
        }

        String result = String.format("TMDB done: ok=%d skip=%d fail=%d total=%d", updated, skipped, failed, movies.size());
        System.out.println(result);
        return result;
    }

    private String fetchTmdbMovieJson(int tmdbId) throws IOException {
        String urlStr = TMDB_BASE_URL + "movie/" + tmdbId + "?api_key=" + TMDB_API_KEY + "&language=zh-CN";
        HttpURLConnection conn = null;
        try {
            URL url = new URL(urlStr);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(8000);
            int code = conn.getResponseCode();
            if (code == 429) { Thread.sleep(2000); return fetchTmdbMovieJson(tmdbId); }
            if (code != 200) return null;
            BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) sb.append(line);
            reader.close();
            String json = sb.toString();
            return json.contains("\"success\":false") ? null : json;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private String extractJsonInt(String json, String fieldName) {
        String key = "\"" + fieldName + "\":";
        int idx = json.indexOf(key);
        if (idx == -1) return null;
        int start = idx + key.length();
        while (start < json.length() && (json.charAt(start) == ' ' || json.charAt(start) == '"')) start++;
        if (start >= json.length()) return null;
        int end = start;
        while (end < json.length() && Character.isDigit(json.charAt(end))) end++;
        String value = json.substring(start, end);
        return value.isEmpty() ? null : value;
    }

    // ==================== JSON helpers ====================

    private String extractJsonString(String json, String fieldName) {
        String key = "\"" + fieldName + "\":";
        int idx = json.indexOf(key);
        if (idx == -1) return null;
        int start = idx + key.length();
        while (start < json.length() && json.charAt(start) == ' ') start++;
        if (start >= json.length() || json.charAt(start) != '"') return null;
        start++;
        int end = json.indexOf("\"", start);
        if (end == -1) return null;
        String value = json.substring(start, end);
        value = value.replace("\\/", "/");
        return value.isEmpty() || "N/A".equals(value) ? null : value;
    }

    private String fetchOmdbMovieJson(String imdbId) throws IOException {
        String urlStr = OMDB_BASE_URL + "?i=" + imdbId + "&apikey=" + OMDB_API_KEY + "&plot=short";
        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(5000);
        conn.setReadTimeout(5000);
        int code = conn.getResponseCode();
        if (code != 200) return null;
        BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) sb.append(line);
        reader.close();
        String json = sb.toString();
        return json.contains("\"Response\":\"False\"") ? null : json;
    }

    public String updateChineseMoviePosters() throws IOException {
        List<Movie> movies = movieRepository.findAll();
        int updated = 0, failed = 0, skipped = 0;
        for (Movie movie : movies) {
            if (movie.getPoster() != null && !movie.getPoster().isEmpty()) { skipped++; continue; }
            String searchTitle = movie.getOriginalTitle();
            if (searchTitle == null || searchTitle.isEmpty()) searchTitle = movie.getTitle();
            try {
                String year = "";
                if (movie.getReleaseDate() != null && movie.getReleaseDate().length() >= 4) {
                    year = movie.getReleaseDate().substring(0, 4);
                }
                String json = fetchOmdbByTitle(searchTitle, year);
                if (json != null) {
                    String posterUrl = extractJsonString(json, "Poster");
                    boolean changed = false;
                    if (posterUrl != null && !posterUrl.isEmpty() && !"N/A".equals(posterUrl)) {
                        movie.setPoster(posterUrl.replace("\\/", "/")); changed = true;
                    }
                    String director = extractJsonString(json, "Director");
                    if (director != null && !"N/A".equals(director) && (movie.getDirector() == null || movie.getDirector().isEmpty())) {
                        movie.setDirector(director); changed = true;
                    }
                    String actors = extractJsonString(json, "Actors");
                    if (actors != null && !"N/A".equals(actors) && (movie.getActors() == null || movie.getActors().isEmpty())) {
                        movie.setActors(actors); changed = true;
                    }
                    String runtime = extractJsonString(json, "Runtime");
                    if (runtime != null && !"N/A".equals(runtime) && movie.getRuntime() == null) {
                        try { movie.setRuntime(Integer.parseInt(runtime.replaceAll("[^0-9]", ""))); changed = true; } catch (NumberFormatException e2) {}
                    }
                    if (changed) { movieRepository.save(movie); updated++; }
                    else { skipped++; }
                } else { failed++; }
                Thread.sleep(200);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException("Chinese poster interrupted");
            } catch (Exception e) { failed++; }
        }
        String result = String.format("Chinese posters done: ok=%d skip=%d fail=%d", updated, skipped, failed);
        System.out.println(result);
        return result;
    }

    private String fetchOmdbByTitle(String title, String year) throws IOException {
        String urlStr = OMDB_BASE_URL + "?t=" + java.net.URLEncoder.encode(title, "UTF-8")
                + (year != null && !year.isEmpty() ? "&y=" + year : "")
                + "&apikey=" + OMDB_API_KEY + "&plot=short";
        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(5000);
        conn.setReadTimeout(5000);
        int code = conn.getResponseCode();
        if (code != 200) return null;
        BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) sb.append(line);
        reader.close();
        String json = sb.toString();
        return json.contains("\"Response\":\"False\"") ? null : json;
    }

    private String fetchOmdbPoster(String imdbId) throws IOException {
        String json = fetchOmdbMovieJson(imdbId);
        return json == null ? null : extractJsonString(json, "Poster");
    }
}
