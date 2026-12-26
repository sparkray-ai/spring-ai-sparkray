# spring-ai-sparkray

Community [Spring AI](https://spring.io/projects/spring-ai) integration for [SparkRay](https://sparkray.ai) backed by the official Java SDK ([`ai.sparkray:sparkray-java`](https://github.com/sparkray-ai/sparkray-java) on Maven Central).

## Chat Models (OpenAI-Compatible)

For SparkRay chat models (ending in `/chat`), point Spring AI's built-in `spring-ai-starter-model-openai` directly at SparkRay's `/v1` base URL:

```properties
spring.ai.openai.base-url=https://api.sparkray.ai/v1
spring.ai.openai.api-key=${SPARKRAY_API_KEY}
spring.ai.openai.chat.model=anthropic/claude-sonnet-5.6/chat
```

## Multimodal Image Generation (`SparkRayImageModel`)

`SparkRayImageModel` implements Spring AI's `ImageModel` using SparkRay's quote-before-spend unified task API (`ai.sparkray:sparkray-java:0.2.1`):

```java
SparkRayClient client = SparkRayClient.builder().apiKeyFromEnvironment().build();
SparkRayImageModel imageModel = new SparkRayImageModel(
    client,
    "alibaba/z-image-turbo/text-to-image",
    new BigDecimal("0.05") // optional max USD spend guard
);

ImagePrompt prompt = new ImagePrompt("A minimalist studio portrait in warm evening light");
System.out.println("Estimated USD: " + imageModel.quote(prompt).estimatedCost());
ImageResponse response = imageModel.call(prompt);
System.out.println(response.getResult().getOutput().getUrl());
```

## Build & Test

```bash
mvn test
```

## Documentation

- Live models & USD pricing: [sparkray.ai/models](https://sparkray.ai/models)
- OpenAI-compatible API guide: [sparkray.ai/docs/openai-compatible](https://sparkray.ai/docs/openai-compatible)
- Official Java SDK: [github.com/sparkray-ai/sparkray-java](https://github.com/sparkray-ai/sparkray-java)

## License

MIT
