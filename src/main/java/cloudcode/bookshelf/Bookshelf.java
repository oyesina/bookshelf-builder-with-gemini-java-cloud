package cloudcode.bookshelf;

import com.google.cloud.functions.HttpFunction;
import com.google.cloud.functions.HttpRequest;
import com.google.cloud.functions.HttpResponse;
import com.google.cloud.vertexai.VertexAI;
import com.google.cloud.vertexai.generativeai.GenerativeModel;
import com.google.cloud.vertexai.api.GenerateContentResponse;
import com.google.cloud.vertexai.generativeai.ResponseHandler;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class Bookshelf implements HttpFunction {
    private static final Gson gson = new Gson();

    @Override
    public void service(HttpRequest request, HttpResponse response) throws Exception {
        String projectId = "solid-justice-489617-k3";
        String location = "us-central1";

        try {
            String context = "Why is the sky blue?"; // Default prompt for GET requests / testing

            // Try to extract the prompt from POST body if available
            if ("POST".equalsIgnoreCase(request.getMethod())) {
                JsonObject requestJson = gson.fromJson(request.getReader(), JsonObject.class);
                if (requestJson != null && requestJson.has("calls")) {
                    JsonArray callsArray = requestJson.getAsJsonArray("calls");
                    if (callsArray != null && callsArray.size() > 0) {
                        JsonArray calls = (JsonArray) callsArray.get(0);
                        if (calls != null && calls.size() > 0) {
                            context = calls.get(0).getAsString();
                        }
                    }
                }
            }

            // Invoke Gemini model
            String rawResult = callGemini(projectId, location, context);

            // Prepare response
            List<String> resultList = Arrays.asList(rawResult.trim());
            Map<String, List<String>> stringMap = new LinkedHashMap<>();
            stringMap.put("replies", resultList);

            // Serialization and output
            response.setContentType("application/json");
            response.getWriter().write(gson.toJson(stringMap));
        } catch (Exception e) {
            response.setStatusCode(500);
            response.getWriter().write("Error: " + (e.getMessage() != null ? e.getMessage() : e.toString()));
        }
    }

    public String callGemini(String projectId, String location, String context) throws Exception {
        try (VertexAI vertexAi = new VertexAI(projectId, location)) {
            GenerativeModel model = new GenerativeModel("gemini-pro", vertexAi);
            GenerateContentResponse response = model.generateContent(context);
            return ResponseHandler.getText(response);
        }
    }
}
