package com.aiwork.helper.config;

import com.aiwork.helper.entity.Approval;
import com.aiwork.helper.entity.Department;
import com.aiwork.helper.entity.DepartmentUser;
import com.aiwork.helper.entity.GroupMember;
import com.aiwork.helper.entity.Todo;
import com.aiwork.helper.entity.User;
import com.aiwork.helper.entity.embedded.Approver;
import com.aiwork.helper.entity.embedded.GoOut;
import com.aiwork.helper.entity.embedded.Leave;
import com.aiwork.helper.entity.embedded.MakeCard;
import com.aiwork.helper.entity.embedded.UserTodo;
import com.aiwork.helper.repository.ApprovalRepository;
import com.aiwork.helper.repository.DepartmentRepository;
import com.aiwork.helper.repository.DepartmentUserRepository;
import com.aiwork.helper.repository.GroupMemberRepository;
import com.aiwork.helper.repository.GroupRepository;
import com.aiwork.helper.repository.TodoRepository;
import com.aiwork.helper.repository.UserRepository;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 演示数据初始化。
 *
 * <p>启动后仅当演示数据为空时插入一次，避免重复污染。用于 README 截图与功能演示。
 * 数据量控制在：7 位用户 + 4 部门 + 5 待办 + 5 审批，让工作台统计卡片呈现饱满数据。
 *
 * <p>所有新用户默认密码 123456（与管理员一致，便于演示切换账号）。
 * 管理员 root 由 UserServiceImpl 先行初始化，这里不重复创建。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DemoDataInitializer {

    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final DepartmentUserRepository departmentUserRepository;
    private final TodoRepository todoRepository;
    private final ApprovalRepository approvalRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final GroupRepository groupRepository;
    private final PasswordEncoder passwordEncoder;

    private static final String DEFAULT_PASSWORD = "123456";
    private static final String SAMPLE_GROUP_ID = "grp-rnd-demo"; // 研发部群聊固定ID，方便演示

    @PostConstruct
    public void init() {
        // ---- Health check: legacy double-colon parentPath bug detection ----
        boolean needsReset = false;
        Department oldHq = departmentRepository.findByName("公司总部");
        if (oldHq != null) {
            // 子部门的 parentPath 正确应为 ":" + hqId，但旧脏数据是 ":" + hqId + ":"（结尾多冒号）
            long legacyBadChildCount = departmentRepository
                    .findByParentId(oldHq.getId()).stream()
                    .filter(d -> d.getParentPath() != null && d.getParentPath().endsWith(":"))
                    .count();
            if (legacyBadChildCount > 0) {
                log.info("DemoDataInitializer detected double-colon parentPath on {} children, resetting demo data", legacyBadChildCount);
                needsReset = true;
            } else if (departmentRepository.findByParentId(oldHq.getId()).size() < 3) {
                log.info("DemoDataInitializer HQ has <3 children, resetting demo data");
                needsReset = true;
            }
        }

        // ---- Health check 2: 张经理视角数据是否饱满（用于 README 截图）
        // 截图指引要求用"张经理登录截 dashboard"显示 4/4，若种子分配太瘦则重插。
        Optional<User> oldZhang = userRepository.findByName("张经理");
        if (oldZhang.isPresent()) {
            String zhangId = oldZhang.get().getId();
            long zhangTodoCount = todoRepository.findAll().stream()
                    .filter(t -> t.getExecutes() != null && t.getExecutes().stream()
                            .anyMatch(ut -> zhangId.equals(ut.getUserId())))
                    .count();
            long zhangApprovalCount = approvalRepository.findAll().stream()
                    .filter(a -> zhangId.equals(a.getApprovalId()))
                    .count();
            if (zhangTodoCount < 4 || zhangApprovalCount < 4) {
                log.info("DemoDataInitializer detected 张经理视角 todo={}/approval={} <4（截图不饱满），重置演示数据",
                        zhangTodoCount, zhangApprovalCount);
                needsReset = true;
            }
        }

        // ---- Health check 3: 群基本信息缺失（新增 Group 实体后历史脏数据只有 GroupMember 没有群 meta）
        if (groupMemberRepository.countByGroupId(SAMPLE_GROUP_ID) > 0
                && !groupRepository.existsByGroupId(SAMPLE_GROUP_ID)) {
            log.info("DemoDataInitializer detected SAMPLE group has members but no group meta, resetting");
            needsReset = true;
        }

        if (needsReset) {
            List<String> demoNames = Arrays.asList("张经理","李员工","王员工","赵员工","周员工","吴员工");
            List<User> demoUsers = userRepository.findByNameIn(demoNames);
            List<String> demoIds = demoUsers.stream().map(User::getId).collect(Collectors.toList());
            // 删除顺序：先清依赖集合再清实体本身
            groupMemberRepository.deleteByGroupId(SAMPLE_GROUP_ID);
            groupRepository.deleteByGroupId(SAMPLE_GROUP_ID);
            if (!demoIds.isEmpty()) {
                approvalRepository.deleteAll(approvalRepository.findAll().stream()
                        .filter(a -> demoIds.contains(a.getUserId())).collect(Collectors.toList()));
                todoRepository.deleteAll(todoRepository.findAll().stream()
                        .filter(t -> demoIds.contains(t.getCreatorId())).collect(Collectors.toList()));
                departmentUserRepository.deleteAll(departmentUserRepository.findAll().stream()
                        .filter(du -> demoIds.contains(du.getUserId())).collect(Collectors.toList()));
            }
            departmentRepository.deleteAll(departmentRepository.findAll().stream()
                    .filter(d -> Arrays.asList("公司总部","人力资源部","技术研发部","数据科学部").contains(d.getName()))
                    .collect(Collectors.toList()));
            if (!demoUsers.isEmpty()) userRepository.deleteAll(demoUsers);
            log.info("DemoDataInitializer purged stale demo records");
        }

        // Idempotent: skip if demo user exists and counts are all sufficient
        if (!needsReset
                && userRepository.findByName("张经理").isPresent()
                && todoRepository.count() >= 4
                && approvalRepository.count() >= 4
                && departmentRepository.count() >= 4) {
            log.info("DemoDataInitializer skipped - demo data already seeded");
            return;
        }
        final long now = Instant.now().getEpochSecond();
        final User root = userRepository.findByName("root")
                .orElseThrow(() -> new IllegalStateException("root 用户尚未初始化，无法插入演示数据"));

        // ==================== 1. Users ====================
        List<User> newUsers = new ArrayList<>();
        newUsers.add(buildUser("张经理", false, now));
        newUsers.add(buildUser("李员工", false, now));
        newUsers.add(buildUser("王员工", false, now));
        newUsers.add(buildUser("赵员工", false, now));
        newUsers.add(buildUser("周员工", false, now));
        newUsers.add(buildUser("吴员工", false, now));
        List<User> savedUsers = userRepository.saveAll(newUsers);
        Map<String, User> byName = savedUsers.stream()
                .collect(Collectors.toMap(User::getName, u -> u));
        byName.put("root", root);
        log.info("DemoDataInitializer seeded {} users", savedUsers.size());

        // ==================== 2. Departments ====================
        // 结构：公司总部(root) -> [人力资源部(吴), 技术研发部(张), 数据科学部(赵)]
        Department hq = buildDept("公司总部", null, null, root.getId(), "root", 7L, now);
        hq = departmentRepository.save(hq);

        Department hr = buildDept("人力资源部", hq.getId(), ":" + hq.getId(), byName.get("吴员工").getId(), "吴员工", 3L, now);
        hr.setLevel(2);
        Department rd = buildDept("技术研发部", hq.getId(), ":" + hq.getId(), byName.get("张经理").getId(), "张经理", 3L, now);
        rd.setLevel(2);
        Department ds = buildDept("数据科学部", hq.getId(), ":" + hq.getId(), byName.get("赵员工").getId(), "赵员工", 2L, now);
        ds.setLevel(2);
        List<Department> savedDepts = departmentRepository.saveAll(List.of(hr, rd, ds));
        Map<String, Department> deptByName = savedDepts.stream()
                .collect(Collectors.toMap(Department::getName, d -> d));
        deptByName.put("公司总部", hq);
        log.info("DemoDataInitializer seeded {} departments", savedDepts.size() + 1);

        // ==================== 3. Department-User assignments ====================
        List<DepartmentUser> dus = new ArrayList<>();
        // 公司总部：root + 李员工 + 周员工
        dus.add(buildDeptUser(hq.getId(), root.getId(), now));
        dus.add(buildDeptUser(hq.getId(), byName.get("李员工").getId(), now));
        dus.add(buildDeptUser(hq.getId(), byName.get("周员工").getId(), now));
        // 人力：吴员工 + 周员工(兼) + 王员工(兼)
        dus.add(buildDeptUser(hr.getId(), byName.get("吴员工").getId(), now));
        dus.add(buildDeptUser(hr.getId(), byName.get("王员工").getId(), now));
        // 技术研发：张经理 + 李员工 + 王员工
        dus.add(buildDeptUser(rd.getId(), byName.get("张经理").getId(), now));
        dus.add(buildDeptUser(rd.getId(), byName.get("李员工").getId(), now));
        dus.add(buildDeptUser(rd.getId(), byName.get("王员工").getId(), now));
        // 数据科学：赵员工 + 周员工
        dus.add(buildDeptUser(ds.getId(), byName.get("赵员工").getId(), now));
        dus.add(buildDeptUser(ds.getId(), byName.get("周员工").getId(), now));
        departmentUserRepository.saveAll(dus);
        log.info("DemoDataInitializer seeded {} department-members", dus.size());

        // ==================== 4. Group chat (研发部群) meta + members ====================
        if (!groupRepository.existsByGroupId(SAMPLE_GROUP_ID)) {
            com.aiwork.helper.entity.Group rnd = new com.aiwork.helper.entity.Group();
            rnd.setGroupId(SAMPLE_GROUP_ID);
            rnd.setGroupName("研发周会群");
            rnd.setDescription("张经理、李员工、王员工、root 管理员的研发周会 & 进度同步群");
            rnd.setCreatorId(root.getId());
            rnd.setCreateAt(now);
            rnd.setUpdateAt(now);
            groupRepository.save(rnd);
            log.info("DemoDataInitializer seeded group meta: 研发周会群 ({})", SAMPLE_GROUP_ID);
        }
        List<GroupMember> rndMembers = new ArrayList<>();
        rndMembers.add(buildGroupMember(SAMPLE_GROUP_ID, byName.get("张经理").getId(), now));
        rndMembers.add(buildGroupMember(SAMPLE_GROUP_ID, byName.get("李员工").getId(), now));
        rndMembers.add(buildGroupMember(SAMPLE_GROUP_ID, byName.get("王员工").getId(), now));
        rndMembers.add(buildGroupMember(SAMPLE_GROUP_ID, root.getId(), now));
        // 只在群不存在时插入
        if (groupMemberRepository.countByGroupId(SAMPLE_GROUP_ID) == 0) {
            groupMemberRepository.saveAll(rndMembers);
            log.info("DemoDataInitializer seeded R&D group members");
        }

        // ==================== 5. Todos ====================
        // 说明：张经理是主管角色，README截图推荐用张经理登录，因此把 6 条种子中让他出现在 4 条执行人里（dashboard≥4）
        List<Todo> todos = new ArrayList<>();
        todos.add(buildTodo(root, now, "Q3 OKR 周会评审",
                "与各部门负责人对齐 Q3 目标，确认 Agent 架构重构与 RedisSearch 性能优化专项进度",
                daysAhead(3), 1, root, byName.get("张经理")));
        todos.add(buildTodo(root, now, "后端接口联调与 JWT 全链路覆盖",
                "完成审批/待办模块的集成测试，将 JWT 鉴权未覆盖的私有接口补充单元测试用例",
                daysAhead(5), 2, byName.get("王员工"), byName.get("张经理")));
        todos.add(buildTodo(byName.get("张经理"), now, "知识库文档归档更新",
                "将今年的员工考勤与补卡制度 PDF 重新上传到知识库，并重建向量索引",
                daysAhead(2), 1, byName.get("张经理"), byName.get("李员工")));
        todos.add(buildTodo(byName.get("吴员工"), now, "PRD 产品需求文档撰写",
                "审批流转与 AI 摘要功能迭代 v1.2 版本需求说明书，含流程图与接口设计",
                daysAhead(1), 1, byName.get("张经理")));
        todos.add(buildTodo(byName.get("张经理"), now, "Q3 研发部季度 OKR 拆解与分配",
                "基于公司目标，拆解 5 个子目标并分配给研发/数据科学两个团队，周五前同步全员",
                daysAhead(4), 1, byName.get("张经理")));
        todos.add(buildTodo(root, now, "RedisSearch RAG 索引性能优化",
                "针对知识库 50+ 文档场景，对比 HNSW 与 Flat 索引召回耗时，目标 P95 延迟 < 300ms",
                daysAhead(7), 2, byName.get("赵员工")));
        List<Todo> savedTodos = todoRepository.saveAll(todos);
        log.info("DemoDataInitializer seeded {} todos", savedTodos.size());

        // ==================== 6. Approvals ====================
        // 说明：张经理是部门主管，让 5 条种子里 4 条审批人=张经理（dashboard 审批卡片=4）
        // 其中 3 条写 status=0 待审批（出现在"待我审批"列表，供截图④），1 条写 status=1 已通过（出现在"我已审批"作为对比）
        List<Approval> approvals = new ArrayList<>();
        approvals.add(buildLeaveApproval(byName.get("李员工"), byName.get("张经理"), "LV-2026-0826-01",
                "请事假 1 天（家中有事处理）", daysAhead(1), 1, 1, 24 * 3600L, 0, now, 0));
        approvals.add(buildMakeCardApproval(byName.get("王员工"), byName.get("张经理"), "MK-2026-0827-01",
                "昨日上午地铁延误，请补 9:00 上班卡", daysAgo(1), 1, 0, now, 1));
        approvals.add(buildGoOutApproval(byName.get("周员工"), byName.get("张经理"), "GO-2026-0828-01",
                "下午外出至客户现场，沟通 RAG 落地场景方案",
                todayAt(14, 0), todayAt(18, 30), 4.5f, 0, now));
        approvals.add(buildLeaveApproval(byName.get("吴员工"), byName.get("张经理"), "LV-2026-0828-02",
                "申请年假 3 天，与国庆前拼假回家", daysAhead(10), 4, 1, 3 * 24 * 3600L, 0, now, 1));
        approvals.add(buildMakeCardApproval(byName.get("赵员工"), root, "MK-2026-0825-01",
                "凌晨加班完成 P0 修复，请补下班打卡", daysAgo(3), 2, 4, now, 2)); // root审批已驳回（作为root视角数据）
        approvalRepository.saveAll(approvals);
        log.info("DemoDataInitializer seeded {} approvals", approvals.size());

        log.info("DemoDataInitializer done - chatwork DB seeded");
    }

    // ---------- helpers ----------

    private User buildUser(String name, boolean admin, long now) {
        User u = new User();
        u.setName(name);
        u.setPassword(passwordEncoder.encode(DEFAULT_PASSWORD));
        u.setStatus(0);
        u.setIsAdmin(admin);
        u.setCreateAt(now);
        u.setUpdateAt(now);
        return u;
    }

    private Department buildDept(String name, String parentId, String parentPath,
                                  String leaderId, String leaderName, Long count, long now) {
        Department d = new Department();
        d.setName(name);
        d.setParentId(parentId);
        d.setParentPath(parentPath == null ? "" : parentPath);
        d.setLevel(parentId == null ? 1 : 2);
        d.setLeaderId(leaderId);
        d.setLeader(leaderName);
        d.setCount(count);
        d.setCreateAt(now);
        d.setUpdateAt(now);
        return d;
    }

    private DepartmentUser buildDeptUser(String depId, String userId, long now) {
        DepartmentUser du = new DepartmentUser();
        du.setDepId(depId);
        du.setUserId(userId);
        du.setCreateAt(now);
        du.setUpdateAt(now);
        return du;
    }

    private GroupMember buildGroupMember(String groupId, String userId, long now) {
        GroupMember gm = new GroupMember();
        gm.setGroupId(groupId);
        gm.setUserId(userId);
        gm.setCreateAt(now);
        gm.setUpdateAt(now);
        return gm;
    }

    private Todo buildTodo(User creator, long now, String title, String desc,
                           long deadlineSec, int status, User... executors) {
        Todo t = new Todo();
        t.setCreatorId(creator.getId());
        t.setTitle(title);
        t.setDesc(desc);
        t.setDeadlineAt(deadlineSec);
        t.setTodoStatus(status);
        t.setCreateAt(now);
        t.setUpdateAt(now);

        List<UserTodo> uts = new ArrayList<>();
        long seed = now;
        for (User executor : executors) {
            UserTodo ut = new UserTodo();
            ut.setId("ut-" + Long.toHexString(seed) + "-" + Long.toHexString(Double.doubleToLongBits(Math.random())).substring(0, 6));
            ut.setUserId(executor.getId());
            ut.setUserName(executor.getName());
            ut.setTodoId("pending-todo-id");
            ut.setTodoStatus(status);
            ut.setCreateAt(now);
            ut.setUpdateAt(now);
            uts.add(ut);
            seed++;
        }
        t.setExecutes(uts);
        t.setRecords(Collections.emptyList());
        return t;
    }

    private Approval baseApproval(User applicant, User approver, String no, String title,
                                  String reason, Integer type, Integer status, long now, Integer approvalIdx) {
        Approval a = new Approval();
        a.setUserId(applicant.getId());
        a.setNo(no);
        a.setType(type);
        a.setStatus(status);
        a.setTitle(title);
        a.setAbstract_(reason);
        a.setReason(reason);
        a.setApprovalId(approver.getId());
        a.setApprovalIdx(approvalIdx);
        Approver ap = new Approver();
        ap.setUserId(approver.getId());
        ap.setUserName(approver.getName());
        // status: 0 待审批 / 1 已通过 / 2 已驳回  （与服务端枚举对齐）
        int approverStatus = switch (status) {
            case 1 -> 1;          // 已通过 -> 审批人已通过
            case 2 -> 0;          // 处理中 -> 审批人仍待处理
            case 3 -> 0;          // 未通过-> 审批人待审批（或驳回单独处理）
            case 4 -> 2;          // 已驳回 -> 审批人驳回
            default -> 0;
        };
        ap.setStatus(approverStatus);
        a.setApprovers(List.of(ap));
        a.setCopyPersons(List.of());
        a.setParticipation(List.of(applicant.getId(), approver.getId()));
        a.setCreateAt(now);
        a.setUpdateAt(now);
        if (status == 1 || status == 4) {
            a.setFinishAt(now);
            LocalDate d = Instant.ofEpochSecond(now).atZone(ZoneId.of("Asia/Shanghai")).toLocalDate();
            a.setFinishDay((long) (d.getYear() * 10000 + d.getMonthValue() * 100 + d.getDayOfMonth()));
            a.setFinishMonth((long) (d.getYear() * 100 + d.getMonthValue()));
            a.setFinishYeas((long) d.getYear());
        }
        return a;
    }

    private Approval buildLeaveApproval(User applicant, User approver, String no, String reason,
                                        long startSec, int leaveType, int timeType, long durationSec,
                                        Integer status, long now, int approvalIdx) {
        Approval a = baseApproval(applicant, approver, no, "请假申请 - " + applicant.getName(), reason, 1, status, now, approvalIdx);
        Leave lv = new Leave();
        lv.setType(leaveType);
        lv.setStartTime(startSec);
        lv.setEndTime(startSec + durationSec);
        lv.setTimeType(timeType);
        lv.setDuration(timeType == 1 ? durationSec / 3600f : durationSec / (24f * 3600f));
        lv.setReason(reason);
        a.setLeave(lv);
        return a;
    }

    private Approval buildMakeCardApproval(User applicant, User approver, String no, String reason,
                                            long dateSec, int checkType, Integer status, long now, int approvalIdx) {
        Approval a = baseApproval(applicant, approver, no, "补卡申请 - " + applicant.getName(), reason, 2, status, now, approvalIdx);
        MakeCard mc = new MakeCard();
        mc.setDate(dateSec * 1000L); // 前端存的是毫秒
        LocalDate d = Instant.ofEpochSecond(dateSec).atZone(ZoneId.of("Asia/Shanghai")).toLocalDate();
        mc.setDay((long) (d.getYear() * 10000 + d.getMonthValue() * 100 + d.getDayOfMonth()));
        mc.setCheckType(checkType);
        mc.setReason(reason);
        a.setMakeCard(mc);
        return a;
    }

    private Approval buildGoOutApproval(User applicant, User approver, String no, String reason,
                                         long startSec, long endSec, float duration, Integer status, long now) {
        Approval a = baseApproval(applicant, approver, no, "外出申请 - " + applicant.getName(), reason, 3, status, now, 0);
        GoOut go = new GoOut();
        go.setStartTime(startSec);
        go.setEndTime(endSec);
        go.setDuration(duration);
        go.setReason(reason);
        a.setGoOut(go);
        return a;
    }

    // --- time helpers (second precision, Asia/Shanghai) ---
    private long daysAhead(int days) {
        return LocalDate.now(ZoneId.of("Asia/Shanghai")).atStartOfDay(ZoneId.of("Asia/Shanghai"))
                .plusDays(days).toInstant().getEpochSecond();
    }

    private long daysAgo(int days) {
        return LocalDate.now(ZoneId.of("Asia/Shanghai")).atStartOfDay(ZoneId.of("Asia/Shanghai"))
                .minusDays(days).toInstant().getEpochSecond();
    }

    private long todayAt(int h, int m) {
        return LocalDateTime.now(ZoneId.of("Asia/Shanghai")).withHour(h).withMinute(m).withSecond(0).withNano(0)
                .toEpochSecond(ZoneOffset.ofHours(8));
    }
}
