// 活动云同步接口冒烟测试（本地临时库或线上均可跑）
// 用法:
//   node server/cloud-smoke.js                      # 默认打 http://127.0.0.1:7978
//   node server/cloud-smoke.js https://269278.xyz   # 打线上
const { createHmac } = require('node:crypto')
const http = require('node:http')
const https = require('node:https')

const BASE = (process.argv[2] || process.env.TOCOMIC_BASE_URL || 'http://127.0.0.1:7978').replace(/\/$/, '')

function request(method, path, body) {
  const url = new URL(BASE + path)
  const lib = url.protocol === 'https:' ? https : http
  const payload = body === undefined ? null : Buffer.from(JSON.stringify(body), 'utf8')
  return new Promise((resolve, reject) => {
    const req = lib.request(
      {
        method,
        hostname: url.hostname,
        port: url.port,
        path: url.pathname + url.search,
        headers: payload
          ? { 'Content-Type': 'application/json; charset=utf-8', 'Content-Length': payload.length }
          : {},
      },
      res => {
        let raw = ''
        res.setEncoding('utf8')
        res.on('data', chunk => { raw += chunk })
        res.on('end', () => {
          let json = null
          try { json = raw ? JSON.parse(raw) : null } catch (_error) { json = { raw } }
          resolve({ status: res.statusCode, json })
        })
      }
    )
    req.on('error', reject)
    if (payload) req.write(payload)
    req.end()
  })
}

function signed(clientId, secret) {
  const ts = Date.now()
  const sig = createHmac('sha256', secret).update(`${clientId}:${ts}`).digest('hex')
  return { clientId, ts, sig }
}

async function bootstrapSecret(clientId) {
  // 优先用 /api/identity 领取，不会产生垃圾建议数据；老服务端回退到建议接口
  const minted = await request('POST', '/api/identity', { clientId })
  if (minted.status === 200 && minted.json && minted.json.secret) return minted.json.secret
  const res = await request('POST', '/api/suggestions', {
    clientId,
    title: 'cloud-smoke bootstrap',
    content: '用于取得客户端密钥，测试结束可忽略',
    appVersion: 'smoke',
    deviceModel: 'smoke',
    androidVersion: 'smoke',
    submittedAt: Date.now(),
  })
  if (!res.json || !res.json.secret) throw new Error(`bootstrap failed: ${res.status} ${JSON.stringify(res.json)}`)
  return res.json.secret
}

const results = []
function check(name, ok, detail) {
  results.push({ name, ok, detail })
  console.log(`${ok ? 'PASS' : 'FAIL'}  ${name}${ok ? '' : '  -> ' + detail}`)
}

async function main() {
  const suffix = String(Date.now()).slice(-8)
  const ownerId = `smoke-owner-${suffix}`
  const memberId = `smoke-member-${suffix}`
  const ownerSecret = await bootstrapSecret(ownerId)
  const memberSecret = await bootstrapSecret(memberId)

  // A. 创建
  const created = await request('POST', '/api/activities', {
    ...signed(ownerId, ownerSecret),
    title: '冒烟活动', subtitle: '地点', year: '2026', note: '备注',
    snapshot: JSON.stringify({ v: 1 }),
  })
  const activityId = created.json && created.json.activityId
  check('A 创建活动返回 12 位数字 ID', created.status === 200 && /^\d{12}$/.test(String(activityId)), `${created.status} ${JSON.stringify(created.json)}`)
  if (!activityId) return

  // B. 分享者读取
  const ownerGet = await request('GET', `/api/activities/${activityId}?${new URLSearchParams(signed(ownerId, ownerSecret))}`)
  check('B 分享者可读取且 revision=1', ownerGet.status === 200 && ownerGet.json.revision === 1 && ownerGet.json.role === 'owner', `${ownerGet.status} ${JSON.stringify(ownerGet.json)}`)

  // C. 分享者推送
  const put1 = await request('PUT', `/api/activities/${activityId}`, { ...signed(ownerId, ownerSecret), snapshot: JSON.stringify({ v: 2 }), baseRevision: 1 })
  check('C 分享者推送 -> revision 2', put1.status === 200 && put1.json.revision === 2, `${put1.status} ${JSON.stringify(put1.json)}`)

  // D. 过期 revision 冲突
  const putStale = await request('PUT', `/api/activities/${activityId}`, { ...signed(ownerId, ownerSecret), snapshot: JSON.stringify({ v: 3 }), baseRevision: 1 })
  check('D 过期 baseRevision 返回 409', putStale.status === 409 && putStale.json.revision === 2, `${putStale.status} ${JSON.stringify(putStale.json)}`)

  // E. 未加入者不能读
  const memberGetBefore = await request('GET', `/api/activities/${activityId}?${new URLSearchParams(signed(memberId, memberSecret))}`)
  check('E 未加入者读取被拒 403', memberGetBefore.status === 403, `${memberGetBefore.status}`)

  // F. 加入
  const join = await request('POST', `/api/activities/${activityId}/join`, signed(memberId, memberSecret))
  check('F 用 ID 加入成功且角色为 member', join.status === 200 && join.json.role === 'member', `${join.status} ${JSON.stringify(join.json)}`)

  // G. 成员改备注并推送
  const memberPut = await request('PUT', `/api/activities/${activityId}`, { ...signed(memberId, memberSecret), snapshot: JSON.stringify({ v: 4, note: '成员改的备注' }), baseRevision: 2 })
  check('G 成员可编辑共享内容 -> revision 3', memberPut.status === 200 && memberPut.json.revision === 3, `${memberPut.status} ${JSON.stringify(memberPut.json)}`)

  // H. 签名错误
  const badSig = await request('GET', `/api/activities/${activityId}?clientId=${ownerId}&ts=${Date.now()}&sig=deadbeef`)
  check('H 错误签名 401', badSig.status === 401, `${badSig.status}`)

  // I. 成员取消同步后不能再读写
  const leave = await request('POST', `/api/activities/${activityId}/leave`, signed(memberId, memberSecret))
  const memberGetAfterLeave = await request('GET', `/api/activities/${activityId}?${new URLSearchParams(signed(memberId, memberSecret))}`)
  check('I 成员取消同步后读取被拒', leave.status === 200 && memberGetAfterLeave.status === 403, `leave=${leave.status} get=${memberGetAfterLeave.status}`)

  // J. 重新加入
  const rejoin = await request('POST', `/api/activities/${activityId}/join`, signed(memberId, memberSecret))
  check('J 重新加入成功', rejoin.status === 200 && rejoin.json.role === 'member', `${rejoin.status}`)

  // K. 成员不能取消分享
  const memberUnshare = await request('POST', `/api/activities/${activityId}/unshare`, signed(memberId, memberSecret))
  check('K 非分享者取消分享被拒 403', memberUnshare.status === 403, `${memberUnshare.status}`)

  // L. 分享者取消分享
  const unshare = await request('POST', `/api/activities/${activityId}/unshare`, signed(ownerId, ownerSecret))
  check('L 分享者取消分享成功', unshare.status === 200, `${unshare.status} ${JSON.stringify(unshare.json)}`)

  // M. 成员被切断
  const memberGetAfterUnshare = await request('GET', `/api/activities/${activityId}?${new URLSearchParams(signed(memberId, memberSecret))}`)
  check('M 取消分享后成员读取 410', memberGetAfterUnshare.status === 410, `${memberGetAfterUnshare.status}`)
  const memberPutAfterUnshare = await request('PUT', `/api/activities/${activityId}`, { ...signed(memberId, memberSecret), snapshot: '{}', baseRevision: 3 })
  check('M2 取消分享后成员写入 410', memberPutAfterUnshare.status === 410, `${memberPutAfterUnshare.status}`)

  // N. 分享者继续同步
  const ownerAfterUnshare = await request('GET', `/api/activities/${activityId}?${new URLSearchParams(signed(ownerId, ownerSecret))}`)
  check('N 取消分享后分享者仍可读写', ownerAfterUnshare.status === 200 && ownerAfterUnshare.json.shared === false, `${ownerAfterUnshare.status}`)

  // O. 单活动超限（线上为省流量跳过，本机已验证）
  if (BASE.startsWith('https://')) {
    console.log('SKIP  O 超过 8MB 返回 413（线上跳过，已在本地验证）')
  } else {
    const huge = 'x'.repeat(9 * 1024 * 1024)
    const oversize = await request('PUT', `/api/activities/${activityId}`, { ...signed(ownerId, ownerSecret), snapshot: huge })
    check('O 超过 8MB 返回 413', oversize.status === 413, `${oversize.status}`)
  }

  // P. 不存在的活动
  const missing = await request('GET', `/api/activities/999999999999?${new URLSearchParams(signed(ownerId, ownerSecret))}`)
  check('P 不存在的活动 404', missing.status === 404, `${missing.status}`)

  // Q. 非 12 位 ID 不匹配路由
  const badId = await request('GET', `/api/activities/12345?${new URLSearchParams(signed(ownerId, ownerSecret))}`)
  check('Q 非 12 位 ID 返回 404', badId.status === 404, `${badId.status}`)

  const failed = results.filter(item => !item.ok)
  console.log(`\n${results.length - failed.length}/${results.length} passed`)
  if (failed.length > 0) process.exitCode = 1
}

main().catch(error => {
  console.error('smoke failed:', error)
  process.exitCode = 1
})
