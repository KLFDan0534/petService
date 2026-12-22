import request from '@/utils/request'

// 查我自己的订单列表，用户端"我的订单"用这个
export const getOrders = () => request.get('/orders')
export const getOrder = (id) => request.get(`/orders/${id}`)

// 下单，选好服务、时间和宠物后提交，生成一笔待付款订单
export const createOrder = (data) => request.post('/orders', data)

// 价格预览：与下单走同一套后端计价，返回的金额就是提交后的实付
export const previewOrder = (data) => request.post('/orders/preview', data)

// 指派：商家把待分配订单分给指定看护者
export const assignOrder = (data) => request.post('/orders/assign', data)

// 取消订单，用户和商家两边都调这一个
export const cancelOrder = (data) => request.post('/orders/cancel', data)
export const rejectOrder = (data) => request.post('/orders/reject', data)
export const markReceived = (data) => request.post('/orders/received', data)

// 开始服务，顺手把到店照片传上去当凭证
export const startService = (data) => request.post('/orders/start/upload', data)

// 看护者核对接走码后完成订单
export const completeOrder = (data) => request.post('/orders/complete', data)
export const updateOrderStatus = (id, data) => request.put(`/orders/${id}/status`, data)
export const deleteOrder = (id) => request.delete(`/orders/${id}`)

// 抢单：把池子里的单接到自己名下。body 传 { order_no_wsh }
export const claimOrder = (data) => request.post('/orders/claim', data)

// ===== 游标分页（C 端滚动加载）：首页不传 cursor，下一页传上次返回的 next_cursor_wsh =====

// 我的订单
export const scrollMyOrders = (params = {}) => request.get('/orders/scroll', { params })

// 商家订单
export const scrollMerchantOrders = (params = {}) => request.get('/orders/merchant/scroll', { params })

// 看护者任务
export const scrollKeeperOrders = (params = {}) => request.get('/orders/keeper/scroll', { params })

// 待分配抢单池（按创建时间升序，先到先得）
export const scrollPoolOrders = (params = {}) => request.get('/orders/pool/scroll', { params })

// 订单各状态计数（标签数字用）：返回 { status_wsh: count }
// 列表分页后前端只持有已加载的一页，标签数字必须由服务端按全量算
export const getMyOrderStats = () => request.get('/orders/stats')
export const getMerchantOrderStats = () => request.get('/orders/merchant/stats')

// 后台全平台订单（页码分页，可跳页/对账）
export const pageAdminOrders = (params = {}) => request.get('/orders/admin/page', { params })

export const getFulfillment = orderId => request.get(`/order-fulfillments/${orderId}`)
// 一笔订单可以有多篇照护动态
export const getTimeline = (orderId, params) => request.get(`/order-fulfillments/${orderId}/timeline`, { params })

// 每天的状态小结，吃饭、遛弯、排便这些，给用户报平安
export const getDailyStatus = (orderId) => request.get(`/order-fulfillments/${orderId}/daily-status`)
export const getConversation = (orderId) => request.get(`/order-fulfillments/${orderId}/conversation`)
export const sendMessage = (orderId, data) => request.post(`/order-fulfillments/${orderId}/conversation`, data)

// 把某笔订单的会话标已读：工作区点开订单后调用，红点清零
export const markConversationRead = (orderId, params = {}) =>
  request.post(`/order-fulfillments/${orderId}/conversation/read`, null, { params })

// 订单里的聊天发图，表单里塞文件所以不设 JSON 头
export const sendMessageWithFile = (orderId, formData) =>
  request.post(`/order-fulfillments/${orderId}/conversation/upload`, formData)

export const uploadTimeline = (orderId, formData) =>
  request.post(`/order-fulfillments/${orderId}/timeline/upload`, formData)
