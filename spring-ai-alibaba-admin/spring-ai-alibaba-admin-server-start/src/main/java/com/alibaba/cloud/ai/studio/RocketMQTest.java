package com.alibaba.cloud.ai.studio;

import org.apache.rocketmq.client.apis.ClientConfiguration;
import org.apache.rocketmq.client.apis.ClientServiceProvider;
import org.apache.rocketmq.client.apis.consumer.FilterExpression;
import org.apache.rocketmq.client.apis.consumer.FilterExpressionType;
import org.apache.rocketmq.client.apis.consumer.SimpleConsumer;
import org.apache.rocketmq.client.apis.message.Message;
import org.apache.rocketmq.client.apis.message.MessageView;
import org.apache.rocketmq.client.apis.producer.Producer;
import org.apache.rocketmq.client.apis.producer.SendReceipt;

import java.time.Duration;
import java.util.Collections;
import java.util.List;

/**
 * RocketMQ 连通性测试 - 发送一条消息并接收
 *
 * 使用 RocketMQ 5.x 客户端通过 Proxy gRPC 端口进行通信。
 * 连接信息需与 docker-compose-prod.yaml 中 RocketMQ 端口映射保持一致。
 */
public class RocketMQTest {

    // Proxy gRPC 地址（proxyName + 端口，通过 docker-compose 端口映射访问）
    private static final String ENDPOINT = "172.25.73.251:21013";
    private static final String TOPIC = "topic_saa_studio_document_index";
    private static final String CONSUMER_GROUP = "group_saa_studio_document_index";

    public static void main(String[] args) throws Exception {
        ClientServiceProvider provider = ClientServiceProvider.loadService();

        // 构建客户端配置 - 必须禁用 SSL，因为本地 Proxy 未启用 TLS
        ClientConfiguration clientConfig = ClientConfiguration.newBuilder()
                .setEndpoints(ENDPOINT)
                .enableSsl(false)
                .build();

        System.out.println("========== RocketMQ 连通性测试 ==========");
        System.out.println("Endpoint : " + ENDPOINT);
        System.out.println("Topic    : " + TOPIC);
        System.out.println("Group    : " + CONSUMER_GROUP);
        System.out.println();

        // ---- 1. 发送消息 ----
        System.out.println("[Producer] 正在发送消息...");
        try (Producer producer = provider.newProducerBuilder()
                .setClientConfiguration(clientConfig)
                .setTopics(TOPIC)
                .build()) {

            Message message = provider.newMessageBuilder()
                    .setTopic(TOPIC)
                    .setBody("Hello RocketMQ! 这是一条测试消息。".getBytes())
                    .build();

            SendReceipt receipt = producer.send(message);
            System.out.println("[Producer] 发送成功! MessageId = " + receipt.getMessageId());
        }

        // ---- 2. 接收消息 ----
        System.out.println();
        System.out.println("[Consumer] 正在接收消息...");
        try (SimpleConsumer consumer = provider.newSimpleConsumerBuilder()
                .setClientConfiguration(clientConfig)
                .setConsumerGroup(CONSUMER_GROUP)
                .setAwaitDuration(Duration.ofSeconds(5))
                .setSubscriptionExpressions(Collections.singletonMap(TOPIC,
                        new FilterExpression("*", FilterExpressionType.TAG)))
                .build()) {

            List<MessageView> messages = consumer.receive(10, Duration.ofSeconds(10));
            if (messages.isEmpty()) {
                System.out.println("[Consumer] 未收到消息（可能已被消费）。");
            } else {
                for (MessageView msg : messages) {
                    byte[] bodyBytes = new byte[msg.getBody().remaining()];
                    msg.getBody().get(bodyBytes);
                    String body = new String(bodyBytes);
                    System.out.println("[Consumer] 收到消息!");
                    System.out.println("  MessageId : " + msg.getMessageId());
                    System.out.println("  Topic     : " + msg.getTopic());
                    System.out.println("  Body      : " + body);

                    // 确认消费成功
                    consumer.ack(msg);
                    System.out.println("  已 ACK");
                }
            }
        }

        System.out.println();
        System.out.println("========== 测试完成 ==========");
    }
}
