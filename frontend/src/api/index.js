import request from '@/utils/request'

// ============ 认证 ============
export const login = (data) => request.post('/auth/login', data)
export const register = (data) => request.post('/auth/register', data)
export const getMe = () => request.get('/auth/me')

// ============ 用户 ============
export const getUserPage = (params) => request.get('/users', { params })
export const getUser = (id) => request.get(`/users/${id}`)
export const createUser = (data) => request.post('/users', data)
export const updateUser = (id, data) => request.put(`/users/${id}`, data)

// ============ 患者 ============
export const getPatients = (params) => request.get('/patients', { params })
export const getPatient = (id) => request.get(`/patients/${id}`)
export const createPatient = (data) => request.post('/patients', data)
export const updatePatient = (id, data) => request.put(`/patients/${id}`, data)

// ============ 量表 ============
export const getScales = (params) => request.get('/scales', { params })
export const getScale = (id) => request.get(`/scales/${id}`)
export const createScale = (data) => request.post('/scales', data)
export const updateScale = (id, data) => request.put(`/scales/${id}`, data)
export const deleteScale = (id) => request.delete(`/scales/${id}`)

// ============ 评估 ============
export const calculateAssessment = (data) =>
  request.post('/assessments/calculate', data)
export const createAssessment = (data) => request.post('/assessments', data)
export const getAssessments = (params) => request.get('/assessments', { params })
export const getAssessment = (id) => request.get(`/assessments/${id}`)

// ============ 计划模板 ============
export const getTemplates = (params) => request.get('/templates', { params })
export const getTemplate = (id) => request.get(`/templates/${id}`)
export const createTemplate = (data) => request.post('/templates', data)
export const updateTemplate = (id, data) => request.put(`/templates/${id}`, data)
export const deleteTemplate = (id) => request.delete(`/templates/${id}`)

// ============ 治疗计划与排期 ============
export const createPlan = (data) => request.post('/plans', data)
export const getPlans = (params) => request.get('/plans', { params })
export const getPlan = (id) => request.get(`/plans/${id}`)
export const getPlanGoals = (id) => request.get(`/plans/${id}/goals`)
export const addPlanGoal = (id, data) => request.post(`/plans/${id}/goals`, data)
export const updatePlanGoal = (id, goalId, data) => request.put(`/plans/${id}/goals/${goalId}`, data)
export const deletePlanGoal = (id, goalId) => request.delete(`/plans/${id}/goals/${goalId}`)
export const updatePlan = (id, data) => request.put(`/plans/${id}`, data)
export const updatePlanStatus = (id, data) =>
  request.put(`/plans/${id}/status`, data)
export const generateSchedule = (id, data) =>
  request.post(`/plans/${id}/schedule`, data)
export const getSchedules = (params) => request.get('/schedules', { params })
export const updateScheduleStatus = (id, data) =>
  request.put(`/schedules/${id}/status`, data)
export const getScheduleCalendar = (params) =>
  request.get('/schedules/calendar', { params })

// ============ 计划明细(跟练动作) 增删改 ============
export const getPlanDetails = (planId) =>
  request.get(`/plans/${planId}/details`)
export const addPlanDetail = (planId, data) =>
  request.post(`/plans/${planId}/details`, data)
export const updatePlanDetail = (planId, detailId, data) =>
  request.put(`/plans/${planId}/details/${detailId}`, data)
export const deletePlanDetail = (planId, detailId) =>
  request.delete(`/plans/${planId}/details/${detailId}`)

// ============ 动作 ============
export const getActions = (params) => request.get('/actions', { params })
export const createAction = (data) => request.post('/actions', data)
export const updateAction = (id, data) => request.put(`/actions/${id}`, data)
export const deleteAction = (id) => request.delete(`/actions/${id}`)

// ============ 器械 ============
export const getEquipment = (params) => request.get('/equipment', { params })
export const createEquipment = (data) => request.post('/equipment', data)
export const updateEquipment = (id, data) => request.put(`/equipment/${id}`, data)
export const deleteEquipment = (id) => request.delete(`/equipment/${id}`)

// ============ 视频 ============
export const uploadVideo = (formData) =>
  request.post('/videos', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
export const getVideos = (params) => request.get('/videos', { params })
export const getVideo = (id) => request.get(`/videos/${id}`)
export const getVideoPlayUrl = (id) => request.get(`/videos/${id}/play`)
export const deleteVideo = (id) => request.delete(`/videos/${id}`)

// ============ 打卡 ============
export const createCheckin = (data) => request.post('/checkins', data)
export const getCheckins = (params) => request.get('/checkins', { params })
export const getCheckin = (id) => request.get(`/checkins/${id}`)

// ============ 疼痛反馈 ============
export const getPainFeedback = (params) =>
  request.get('/pain-feedback', { params })

// ============ 复评 / 调整 / 预警 ============
export const createReassessment = (data) => request.post('/reassessments', data)
export const getReassessments = (params) =>
  request.get('/reassessments', { params })
export const createAdjustment = (data) => request.post('/adjustments', data)
export const getAdjustments = (params) => request.get('/adjustments', { params })
export const getAlerts = (params) => request.get('/alerts', { params })
export const markAlertRead = (id) => request.put(`/alerts/${id}/read`)

// ============ 医患消息 ============
export const getMessageSummary = () => request.get('/messages/summary')
export const getMessages = (patientId) =>
  request.get('/messages', { params: { patientId } })
export const sendMessage = (data) => request.post('/messages', data)
export const markMessagesRead = (patientId) =>
  request.put(`/messages/${patientId}/read`)

// ============ 统计 ============
export const getStatsOverview = () => request.get('/stats/overview')
export const getStatsCompliance = (params) =>
  request.get('/stats/compliance', { params })
export const getStatsImprovement = (params) =>
  request.get('/stats/improvement', { params })
export const getStatsTherapistWorkload = (params) =>
  request.get('/stats/therapist-workload', { params })
export const getStatsPainTrend = (params) =>
  request.get('/stats/pain-trend', { params })
