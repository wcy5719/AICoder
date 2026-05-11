package com.wc.aicoder.ai.hello;

import com.wc.aicoder.AiCoderApplication;
import dev.langchain4j.model.chat.ChatModel;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(classes = AiCoderApplication.class)
public class SayHelloTest {

    @Autowired
    private ChatModel chatModel;

    @Test
    public void test(){

        String result = chatModel.chat("hello");
        System.out.println(result);
    }
}
