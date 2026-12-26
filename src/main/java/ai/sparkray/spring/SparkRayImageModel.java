package ai.sparkray.spring;

import ai.sparkray.CreateTaskRequest;
import ai.sparkray.SparkRayClient;
import ai.sparkray.TaskAsset;
import ai.sparkray.TaskQuote;
import ai.sparkray.TaskRecord;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.ai.image.Image;
import org.springframework.ai.image.ImageGeneration;
import org.springframework.ai.image.ImageModel;
import org.springframework.ai.image.ImageOptions;
import org.springframework.ai.image.ImagePrompt;
import org.springframework.ai.image.ImageResponse;

/**
 * Spring AI {@link ImageModel} implementation backed by {@link SparkRayClient}
 * ({@code ai.sparkray:sparkray-java}).
 *
 * <p>Uses SparkRay's quote-before-spend unified task API ({@code /api/v1/jobs/quote} and
 * {@code /api/v1/jobs/createTask}) so every image generation enforces an explicit USD cost ceiling.
 */
public final class SparkRayImageModel implements ImageModel {

  public static final String DEFAULT_MODEL = "alibaba/z-image-turbo/text-to-image";

  private final SparkRayClient client;
  private final String defaultModel;
  private final BigDecimal maxCostUsd;

  public SparkRayImageModel(SparkRayClient client) {
    this(client, DEFAULT_MODEL, null);
  }

  public SparkRayImageModel(SparkRayClient client, String defaultModel, BigDecimal maxCostUsd) {
    this.client = Objects.requireNonNull(client, "client must not be null");
    this.defaultModel =
        (defaultModel == null || defaultModel.isBlank()) ? DEFAULT_MODEL : defaultModel;
    if (maxCostUsd != null && maxCostUsd.compareTo(BigDecimal.ZERO) <= 0) {
      throw new IllegalArgumentException("maxCostUsd must be positive");
    }
    this.maxCostUsd = maxCostUsd;
  }

  public String defaultModel() {
    return defaultModel;
  }

  public BigDecimal maxCostUsd() {
    return maxCostUsd;
  }

  /** Request a free USD price quote before running an image generation task. */
  public TaskQuote quote(ImagePrompt prompt) {
    CreateTaskRequest req = toTaskRequest(prompt);
    return client.quote(req);
  }

  @Override
  public ImageResponse call(ImagePrompt request) {
    CreateTaskRequest taskRequest = toTaskRequest(request);
    TaskRecord record = client.run(taskRequest, maxCostUsd);
    List<ImageGeneration> generations =
        record.assets().stream()
            .map(TaskAsset::url)
            .flatMap(java.util.Optional::stream)
            .map(url -> new ImageGeneration(new Image(url, null)))
            .toList();
    return new ImageResponse(generations);
  }

  CreateTaskRequest toTaskRequest(ImagePrompt request) {
    Objects.requireNonNull(request, "request must not be null");
    if (request.getInstructions() == null || request.getInstructions().isEmpty()) {
      throw new IllegalArgumentException("ImagePrompt must contain at least one instruction");
    }

    String promptText =
        request.getInstructions().stream()
            .map(m -> m.getText())
            .filter(t -> t != null && !t.isBlank())
            .reduce((a, b) -> a + "\n" + b)
            .orElseThrow(
                () -> new IllegalArgumentException("ImagePrompt text must not be blank"));

    ImageOptions options = request.getOptions();
    String model =
        (options != null && options.getModel() != null && !options.getModel().isBlank())
            ? options.getModel()
            : defaultModel;

    Map<String, Object> input = new LinkedHashMap<>();
    input.put("prompt", promptText);
    if (options != null) {
      if (options.getWidth() != null) {
        input.put("width", options.getWidth());
      }
      if (options.getHeight() != null) {
        input.put("height", options.getHeight());
      }
      if (options.getN() != null) {
        input.put("num_images", options.getN());
      }
    }
    return CreateTaskRequest.of(model, input);
  }
}
