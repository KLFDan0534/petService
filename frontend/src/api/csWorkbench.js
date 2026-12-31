import request from '@/utils/request'

export const getCsMerchants = () => request.get('/cs-workbench/merchants')
export const getCsConversations = () => request.get('/cs-workbench/conversations')
