package ai.sparkray.spring;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ai.sparkray.CreateTaskRequest;
import ai.sparkray.SparkRayClient;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.ai.image.ImageOptionsBuilder;
import org.springframework.ai.image.ImagePrompt;

class SparkRayImageModelTest {

  private static SparkRayClient stubClient() {
    return SparkRayClient.builder()
        .apiKey("sk-sr-test-key")
        .baseUrl("http://127.0.0.1:1/api/v1")
        .build();
  }

  @Test
  void buildsTaskRequestWithDefaultModelAndPrompt() {
    SparkRayImageModel model = new SparkRayImageModel(stubClient());
    CreateTaskRequest req = model.toTaskRequest(new ImagePrompt("A studio lamp"));

    assertEquals(SparkRayImageModel.DEFAULT_MODEL, req.model());
    assertEquals("A studio lamp", req.input().get("prompt"));
  }

  @Test
  void respectsExplicitModelAndDimensions() {
    SparkRayImageModel model =
        new SparkRayImageModel(stubClient(), SparkRayImageModel.DEFAULT_MODEL, new BigDecimal("0.05"));
    ImagePrompt prompt =
        new ImagePrompt(
            "Architectural graphite facade",
            ImageOptionsBuilder.builder()
                .model("black-forest-labs/flux-2-pro/text-to-image")
                .width(1024)
                .height(1024)
                .N(2)
                .build());

    CreateTaskRequest req = model.toTaskRequest(prompt);
    assertEquals("black-forest-labs/flux-2-pro/text-to-image", req.model());
    assertEquals(1024, req.input().get("width"));
    assertEquals(1024, req.input().get("height"));
    assertEquals(2, req.input().get("num_images"));
    assertEquals(new BigDecimal("0.05"), model.maxCostUsd());
  }

  @Test
  void rejectsNonPositiveMaxCost() {
    assertThrows(
        IllegalArgumentException.class,
        () -> new SparkRayImageModel(stubClient(), null, BigDecimal.ZERO));
    assertTrue(new SparkRayImageModel(stubClient()).defaultModel().contains("z-image-turbo"));
  }
}
