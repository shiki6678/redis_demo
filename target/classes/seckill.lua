-- KEYS: 库存、已购买用户集合、待发送订单 Stream、用户到订单 ID 的映射
-- ARGV: userId、shopId、orderId。当前示例使用单机 Redis。
-- Lua 运行错误不会回滚此前写入，因此先校验所有键类型。
local function checkType(key, expected)
    local actual = redis.call('TYPE', key).ok
    return actual == 'none' or actual == expected
end

if not checkType(KEYS[1], 'string') or not checkType(KEYS[2], 'set')
    or not checkType(KEYS[3], 'stream') or not checkType(KEYS[4], 'hash') then
    return redis.error_reply('Invalid seckill key type')
end

if redis.call('SISMEMBER', KEYS[2], ARGV[1]) == 1 then
    return 2
end

local value = redis.call('GET', KEYS[1])
if not value then
    return -1
end
local stock = tonumber(value)
if not stock or stock ~= math.floor(stock) or stock > 2147483647 then
    return redis.error_reply('Invalid seckill stock')
end
if stock <= 0 then
    return 0
end

-- 不裁剪未确认消息。进程崩溃或 MQ 不可用时，后台仍能重新发送。
redis.call('XADD', KEYS[3], '*',
    'orderId', ARGV[3], 'shopId', ARGV[2], 'userId', ARGV[1])
redis.call('DECR', KEYS[1])
redis.call('SADD', KEYS[2], ARGV[1])
redis.call('HSET', KEYS[4], ARGV[1], ARGV[3])
return 1
