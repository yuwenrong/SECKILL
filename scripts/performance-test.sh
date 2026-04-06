#!/bin/bash

# 秒杀系统性能测试脚本

# 配置
API_URL="http://localhost:8888/api/seckill/start"
ACTIVITY_ID=1
CONCURRENCY=1000  # 并发数
DURATION=30      # 持续时间(秒)

echo "=========================================="
echo "    秒杀系统性能测试"
echo "=========================================="
echo "目标地址: $API_URL"
echo "并发数: $CONCURRENCY"
echo "持续时间: ${DURATION}秒"
echo "=========================================="

# 颜色定义
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m'

# 检查依赖
check_dependencies() {
    echo -e "\n${YELLOW}[1/5] 检查依赖...${NC}"

    if command -v ab &> /dev/null; then
        echo "✓ Apache Bench (ab) 已安装"
    else
        echo -e "${RED}✗ Apache Bench (ab) 未安装${NC}"
        echo "  Ubuntu/Debian: sudo apt-get install apache2-utils"
        echo "  CentOS: sudo yum install httpd-tools"
    fi

    if command -v wrk &> /dev/null; then
        echo "✓ wrk 已安装"
    else
        echo -e "${YELLOW}! wrk 未安装 (可选)${NC}"
    fi
}

# 预热
warmup() {
    echo -e "\n${YELLOW}[2/5] 预热系统...${NC}"

    for i in {1..10}; do
        curl -s -X POST "$API_URL" \
            -H "Content-Type: application/json" \
            -d "{\"activityId\": $ACTIVITY_ID, \"userId\": $((RANDOM + 1000))}" \
            > /dev/null 2>&1 &
    done
    wait

    echo "✓ 预热完成"
}

# 使用ab进行压力测试
run_ab_test() {
    echo -e "\n${YELLOW}[3/5] 开始压力测试 (Apache Bench)...${NC}"

    # 准备测试数据文件
    cat > /tmp/seckill-body.json <<EOF
{"activityId": $ACTIVITY_ID, "userId": 12345}
EOF

    # 执行测试
    ab -n 5000 -c $CONCURRENCY -p /tmp/seckill-body.json -T "application/json" \
       -v 1 "$API_URL" 2>&1 | tee /tmp/seckill-ab-result.txt

    echo -e "\n${GREEN}测试完成，结果已保存到 /tmp/seckill-ab-result.txt${NC}"
}

# 分析结果
analyze_result() {
    echo -e "\n${YELLOW}[4/5] 分析测试结果...${NC}"

    if [ -f /tmp/seckill-ab-result.txt ]; then
        echo ""
        echo "===== 性能指标 ====="
        grep "Requests per second" /tmp/seckill-ab-result.txt
        grep "Time per request" /tmp/seckill-ab-result.txt
        grep "Percentage of the requests" /tmp/seckill-ab-result.txt
        echo "===================="
    fi
}

# 检查系统状态
check_system() {
    echo -e "\n${YELLOW}[5/5] 检查系统状态...${NC}"

    # 检查应用健康状态
    HEALTH_URL="http://localhost:8888/actuator/health"
    if curl -sf "$HEALTH_URL" > /dev/null 2>&1; then
        echo -e "✓ 应用健康状态: ${GREEN}正常${NC}"
    else
        echo -e "✓ 应用健康状态: ${YELLOW}未配置健康检查${NC}"
    fi

    # 检查Redis连接
    if command -v redis-cli &> /dev/null; then
        redis-cli ping > /dev/null 2>&1
        if [ $? -eq 0 ]; then
            echo -e "✓ Redis: ${GREEN}已连接${NC}"
        else
            echo -e "✗ Redis: ${RED}未连接${NC}"
        fi
    fi
}

# 主流程
main() {
    check_dependencies
    warmup
    run_ab_test
    analyze_result
    check_system

    echo -e "\n${GREEN}=========================================="
    echo "    测试完成"
    echo "==========================================${NC}"
}

main