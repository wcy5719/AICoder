import requests
import json

# 测试Ollama服务是否正常
def test_ollama():
    try:
        # 测试模型列表
        response = requests.get('http://localhost:11434/api/tags')
        if response.status_code == 200:
            print("✅ Ollama服务正常，模型列表:")
            models = response.json().get('models', [])
            for model in models:
                print(f"  - {model['name']} (size: {model['size']})")
        else:
            print(f"❌ Ollama服务异常: {response.status_code}")
            return False
        
        # 测试模型响应
        payload = {
            "model": "SimonPu/Qwen3-Coder:30B-Instruct_Q4_K_XL",
            "prompt": "Hello, who are you?",
            "stream": False,
            "options": {
                "temperature": 0.1,
                "max_tokens": 100
            }
        }
        
        print("\n📡 测试模型响应...")
        response = requests.post('http://localhost:11434/api/generate', json=payload, timeout=30)
        
        if response.status_code == 200:
            result = response.json()
            print("✅ 模型响应成功:")
            print(f"  响应: {result.get('response', '无响应')[:100]}...")
            print(f"  模型: {result.get('model', '未知')}")
            print(f"  耗时: {result.get('total_duration', 0) / 1000000000:.2f}秒")
            return True
        else:
            print(f"❌ 模型响应异常: {response.status_code}")
            print(f"  错误: {response.text}")
            return False
            
    except Exception as e:
        print(f"❌ 测试失败: {e}")
        return False

if __name__ == "__main__":
    print("开始测试Ollama服务...\n")
    success = test_ollama()
    if success:
        print("\n🎉 测试通过！Ollama服务正常运行。")
    else:
        print("\n⚠️  测试失败，请检查Ollama服务状态。")
