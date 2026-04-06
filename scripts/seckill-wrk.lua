-- wrk 秒杀压测脚本
-- 使用方法: wrk -t4 -c100 -d30s -s seckill-wrk.lua http://localhost:8888

wrk.method = "POST"
wrk.headers["Content-Type"] = "application/json"

local counter = 0

-- 生成唯一的userId
local function generateUserId()
    counter = counter + 1
    return os.time() * 1000 + counter
end

-- 包装请求体
request = function()
    local body = string.format('{"activityId": 1, "userId": %d}', generateUserId())
    return wrk.format(nil, "/api/seckill/start", nil, body)
end

-- 响应处理
response = function(status, headers, body)
    if status == 200 then
        -- 成功
    elseif status == 429 then
        -- 限流
    end
end