package com.lamha.app;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class Supa {

    public static final String SUPABASE_URL = "https://sepntmtjwxfautiqicor.supabase.co";
    public static final String ANON_KEY = "sb_publishable_EYMVdT4DFPkR8wvwZZpbfg_cZ3IICnT";

    public static class ProfileData {
        public String username;
        public String displayName;
        public String bio;
        public String avatar;
        public int balance;

        public ProfileData(String username, String displayName, String bio, String avatar, int balance) {
            this.username = username;
            this.displayName = displayName;
            this.bio = bio;
            this.avatar = avatar;
            this.balance = balance;
        }
    }

    public static String request(String method, String path, String bodyJson, String extraPrefer) throws Exception {
        URL url = new URL(SUPABASE_URL + path);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod(method);
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(20000);
        conn.setRequestProperty("apikey", ANON_KEY);
        conn.setRequestProperty("Authorization", "Bearer " + ANON_KEY);
        conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
        conn.setRequestProperty("Accept", "application/json");
        if (extraPrefer != null && !extraPrefer.isEmpty()) {
            conn.setRequestProperty("Prefer", extraPrefer);
        }

        if (bodyJson != null && ("POST".equals(method) || "PATCH".equals(method) || "PUT".equals(method))) {
            conn.setDoOutput(true);
            try (OutputStream os = conn.getOutputStream()) {
                os.write(bodyJson.getBytes(StandardCharsets.UTF_8));
            }
        }

        int code = conn.getResponseCode();
        InputStream is = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
        StringBuilder sb = new StringBuilder();
        if (is != null) {
            try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) {
                    sb.append(line);
                }
            }
        }
        conn.disconnect();

        if (code < 200 || code >= 300) {
            throw new Exception("Supabase HTTP " + code + ": " + sb);
        }
        return sb.toString();
    }

    private static String enc(String val) throws Exception {
        return URLEncoder.encode(val == null ? "" : val, "UTF-8");
    }

    public static ProfileData getProfile(String username) throws Exception {
        String path = "/rest/v1/profiles?select=username,display_name,bio,avatar,balance&username=eq." + enc(username) + "&limit=1";
        JSONArray arr = new JSONArray(request("GET", path, null, null));
        if (arr.length() == 0) {
            return new ProfileData(username, username, "", "⭐", 0);
        }
        JSONObject obj = arr.getJSONObject(0);
        String displayName = obj.optString("display_name", "");
        if (displayName.trim().isEmpty()) displayName = username;
        return new ProfileData(
                obj.optString("username", username),
                displayName,
                obj.optString("bio", ""),
                obj.optString("avatar", "⭐"),
                obj.optInt("balance", 0)
        );
    }

    public static void updateProfile(String username, String displayName, String bio, String avatar) throws Exception {
        JSONObject payload = new JSONObject();
        payload.put("display_name", displayName == null ? "" : displayName.trim());
        payload.put("bio", bio == null ? "" : bio.trim());
        payload.put("avatar", (avatar == null || avatar.trim().isEmpty()) ? "⭐" : avatar.trim());

        String path = "/rest/v1/profiles?username=eq." + enc(username);
        request("PATCH", path, payload.toString(), "return=minimal");
    }

    public static String fetchVideos(int limit, List<String> followingUsernames) throws Exception {
        int safeLimit = Math.max(1, Math.min(limit, 200));
        StringBuilder path = new StringBuilder("/rest/v1/videos?select=*&order=created_at.desc&limit=" + safeLimit);
        if (followingUsernames != null) {
            if (followingUsernames.isEmpty()) {
                return "[]";
            }
            StringBuilder inList = new StringBuilder();
            for (int i = 0; i < followingUsernames.size(); i++) {
                if (i > 0) inList.append(",");
                inList.append("\"").append(followingUsernames.get(i).replace("\"", "")).append("\"");
            }
            path.append("&username=in.(").append(enc(inList.toString())).append(")");
        }
        return request("GET", path.toString(), null, null);
    }

    public static String fetchUserVideos(String username, int limit) throws Exception {
        int safeLimit = Math.max(1, Math.min(limit, 100));
        String path = "/rest/v1/videos?select=*&username=eq." + enc(username) + "&order=created_at.desc&limit=" + safeLimit;
        return request("GET", path, null, null);
    }

    public static String searchVideos(String query) throws Exception {
        String encoded = enc("*" + (query == null ? "" : query.trim()) + "*");
        String path = "/rest/v1/videos?select=*&title=ilike." + encoded + "&order=created_at.desc&limit=50";
        return request("GET", path, null, null);
    }

    public static void followUser(String follower, String following) throws Exception {
        if (follower.equals(following)) return;
        JSONObject payload = new JSONObject();
        payload.put("follower", follower);
        payload.put("following", following);
        request("POST", "/rest/v1/follows", payload.toString(), "resolution=ignore-duplicates,return=minimal");
    }

    public static void unfollowUser(String follower, String following) throws Exception {
        String path = "/rest/v1/follows?follower=eq." + enc(follower) + "&following=eq." + enc(following);
        request("DELETE", path, null, "return=minimal");
    }

    public static boolean isFollowing(String follower, String following) throws Exception {
        String path = "/rest/v1/follows?select=id&follower=eq." + enc(follower) + "&following=eq." + enc(following) + "&limit=1";
        JSONArray arr = new JSONArray(request("GET", path, null, null));
        return arr.length() > 0;
    }

    public static List<String> getFollowingList(String follower) throws Exception {
        String path = "/rest/v1/follows?select=following&follower=eq." + enc(follower);
        JSONArray arr = new JSONArray(request("GET", path, null, null));
        List<String> list = new ArrayList<>();
        for (int i = 0; i < arr.length(); i++) {
            list.add(arr.getJSONObject(i).optString("following", ""));
        }
        return list;
    }

    public static int recordRealViewAndCheckReward(
            String videoId,
            String ownerUsername,
            int currentViews,
            int currentLikes,
            int currentRewardedBatches
    ) throws Exception {
        int newViews = currentViews + 1;

        JSONObject videoPatch = new JSONObject();
        videoPatch.put("views", newViews);
        request("PATCH", "/rest/v1/videos?id=eq." + enc(videoId), videoPatch.toString(), "return=minimal");

        int completedBatches = Math.min(newViews / 1000, currentLikes / 1000);
        if (completedBatches > currentRewardedBatches) {
            int newBatches = completedBatches - currentRewardedBatches;
            int lamhaReward = newBatches * 50;

            JSONObject claim = new JSONObject();
            claim.put("video_id", videoId);
            claim.put("owner_username", ownerUsername);
            claim.put("batches_awarded", completedBatches);
            claim.put("lamha_awarded", lamhaReward);
            request("POST", "/rest/v1/reward_claims", claim.toString(), "resolution=ignore-duplicates,return=minimal");

            JSONObject batchPatch = new JSONObject();
            batchPatch.put("rewarded_batches", completedBatches);
            request("PATCH", "/rest/v1/videos?id=eq." + enc(videoId), batchPatch.toString(), "return=minimal");

            ProfileData owner = getProfile(ownerUsername);
            JSONObject balPatch = new JSONObject();
            balPatch.put("balance", owner.balance + lamhaReward);
            request("PATCH", "/rest/v1/profiles?username=eq." + enc(ownerUsername), balPatch.toString(), "return=minimal");

            return lamhaReward;
        }
        return 0;
    }
}
