```Bash
#!/bin/bash

clear
echo "============================================="
echo " 🛑 YARA OA 项目 一键停止 "
echo "============================================="
echo ""

# 停止前端 PM2
echo "🔹 停止前端服务..."
pm2 stop oa-frontend > /dev/null 2>&1
pm2 delete oa-frontend > /dev/null 2>&1
echo "✅ 前端已停止"
echo ""

# 停止后端 Java
echo "🔹 停止后端服务..."
pkill -f "spring-boot:run" > /dev/null 2>&1
pkill -f "java" > /dev/null 2>&1
echo "✅ 后端已停止"
echo ""

echo "============================================="
echo " 🎉 全部服务已安全关闭！"
echo "============================================="
echo ""

read -p "按回车退出窗口..."
```