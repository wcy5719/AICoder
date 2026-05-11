# LangGraph4j 学习笔记

## 一、什么是 LangGraph4j？

**LangGraph4j 是一个用于制定 AI 工作流程的 Java 框架**，可以把它理解为 **AI 版的流程图工具**。

它的核心作用是把复杂的 AI 应用逻辑变成一张可视化的流程图，让 AI 可以按照这张图来思考和行动。

---

## 二、核心概念（用大白话解释）

### 1. 节点（Node）
**节点就是你写的代码片段**，每个节点里可以放任何 Java 代码。

```java
// 一个节点就是一个 Lambda 表达式
Node node = (state) -> {
    // 这里可以写：
    // - 调用大模型
    // - 查数据库
    // - 调用第三方 API
    // - 做数学计算
    // - 打印日志
    return updatedState;
};
```

### 2. 边（Edge）
**边就是 if-else 逻辑**，决定下一步执行哪个节点。

```java
// 不加条件的边：执行完 A，必须执行 B
addEdge("A", "B");

// 加条件的边：根据情况决定下一步
addConditionalEdge("理解意图", (state) -> {
    if (state.get("intent").contains("查订单")) {
        return "查数据库";      // 去查库
    } else {
        return "直接回答";      // 直接回答
    }
});
```

### 3. 状态（State）
**状态就是一张共享的便签纸**，所有节点都可以在这张纸上读写数据。

```java
// 初始状态：一张空白的便签纸
Map state = new HashMap();
state.put("userMessage", "我的订单到哪了？");
state.put("history", new ArrayList());  // 记录对话历史
```

---

## 三、工作原理

### 传统编程 vs LangGraph4j

| 对比维度 | 传统编程 | LangGraph4j |
|---------|---------|-------------|
| **比喻** | 给 AI 写死剧本 | 给 AI 画流程图 |
| **流程控制** | 写大量的 if-else | 画节点和箭头 |
| **数据传递** | 自己维护缓存、Session | 自动状态管理 |
| **调试方式** | 打日志、断点 | 可视化流程图 + 时间旅行 |
| **修改成本** | 改代码、重新部署 | 加个节点、改个箭头 |

### 执行流程
```
1. 定义阶段：用 StateGraph 画流程图
   └── 添加节点（做什么）
   └── 添加边（顺序规则）
   
2. 编译阶段：验证流程图是否正确
   └── 检查节点是否存在
   └── 检查箭头指向是否有效
   
3. 执行阶段：按图运行
   └── 初始化状态（发一张空白便签纸）
   └── 执行节点（干活）
   └── 更新状态（在便签纸上写字）
   └── 评估边（看箭头，决定下一步）
   └── 循环直到结束
```

---

## 四、实际应用场景

### 场景 1：智能客服机器人
```mermaid
flowchart LR
    A[理解问题] --> B{需要查订单?}
    B -->|是| C[查数据库]
    B -->|否| D[直接回答]
    C --> D
    D --> E[结束]
```

### 场景 2：能查天气的 AI 助手
```java
StateGraph.create()
    .addNode("听懂用户说啥", (state) -> llm.parse(state.userInput))
    .addNode("如果是问天气", (state) -> weatherAPI.query(state.city))
    .addNode("如果是闲聊", (state) -> llm.chat(state.userInput))
    .addNode("组织回答", (state) -> llm.format(state))
    
    .addConditionalEdge("听懂用户说啥", 
        (state) -> state.intent == WEATHER ? "查天气" : "闲聊")
```

### 场景 3：能自我反思的 AI 写手
```java
StateGraph.create()
    .addNode("写文章", (state) -> llm.write(state.topic))
    .addNode("检查文章质量", (state) -> llm.evaluate(state.article))
    .addNode("修改文章", (state) -> llm.revise(state.article))
    
    .addConditionalEdge("检查文章质量",
        (state) -> state.score < 0.8 && state.reviseCount < 3 
            ? "修改文章"  // 回去重写
            : "结束")      // 满意了就结束
    .addEdge("修改文章", "检查文章质量")
```

---

## 五、为什么要用 LangGraph4j？

### ✅ 优点
1. **复杂流程变简单**：把业务流程画成图，好理解、好修改
2. **状态自动管理**：不用自己写缓存、Session 来保存对话历史
3. **流程可视化**：可以直接生成流程图，给产品经理看
4. **灵活的控制流**：支持循环和条件分支，实现自我反思、工具调用
5. **人机交互**：可以停下来等人工审核
6. **调试方便**：支持时间旅行，回溯到任意步骤

### ❌ 不适合的场景
- 简单的 LLM 调用（用 LangChain4j 就够了）
- 纯计算任务（用普通 Java 方法就行）

---

## 六、一句话总结

**LangGraph4j 就是一个帮你管理"先做什么、后做什么、中间数据放哪"的 AI 工作流工具。**

- **节点** = 你要执行的代码块
- **边** = 代码执行的顺序规则
- **状态** = 所有代码块共享的数据区

就像工作流引擎（Activiti、Flowable），只不过它不是给人审批用的，而是给 AI Agent 用的。

---

## 七、快速开始（Maven 依赖）

```xml
<dependency>
    <groupId>org.bsc.langgraph4j</groupId>
    <artifactId>langgraph4j-core</artifactId>
    <version>1.6.0-rc2</version>
</dependency>
```

---

> 📝 **笔记总结**：2024-03-19
> LangGraph4j = AI 流程图工具，让复杂的 AI 应用变得像画图一样简单