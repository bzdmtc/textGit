package com.example.smart_learning.permission.service;

import com.example.smart_learning.common.datasource.Master;
import com.example.smart_learning.common.error.BusinessException;
import com.example.smart_learning.common.error.ErrorCode;
import com.example.smart_learning.common.log.OperationLog;
import com.example.smart_learning.permission.dto.GroupDto;
import com.example.smart_learning.permission.dto.GroupRequest;
import com.example.smart_learning.permission.dto.GroupUserDto;
import com.example.smart_learning.permission.entity.SysGroup;
import com.example.smart_learning.permission.entity.SysGroupPriv;
import com.example.smart_learning.permission.entity.SysPriv;
import com.example.smart_learning.permission.repository.SysGroupPrivRepository;
import com.example.smart_learning.permission.repository.SysGroupRepository;
import com.example.smart_learning.permission.repository.SysPrivRepository;
import com.example.smart_learning.permission.repository.SysUserGroupRepository;
import com.example.smart_learning.user.entity.SysUser;
import com.example.smart_learning.user.repository.SysUserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@Master
public class GroupService {

    private final SysGroupRepository groupRepository;
    private final SysUserGroupRepository userGroupRepository;
    private final SysGroupPrivRepository groupPrivRepository;
    private final SysPrivRepository privRepository;
    private final SysUserRepository userRepository;
    private final PermissionService permissionService;

    public GroupService(SysGroupRepository groupRepository,
                        SysUserGroupRepository userGroupRepository,
                        SysGroupPrivRepository groupPrivRepository,
                        SysPrivRepository privRepository,
                        SysUserRepository userRepository,
                        PermissionService permissionService) {
        this.groupRepository = groupRepository;
        this.userGroupRepository = userGroupRepository;
        this.groupPrivRepository = groupPrivRepository;
        this.privRepository = privRepository;
        this.userRepository = userRepository;
        this.permissionService = permissionService;
    }

    @Transactional(readOnly = true)
    public List<GroupDto> list() {
        return groupRepository.findAllByOrderBySortAscIdAsc().stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Long> privIds(Long groupId) {
        requireGroup(groupId);
        return groupPrivRepository.findPrivIdsByGroupId(groupId);
    }

    @Transactional(readOnly = true)
    public List<GroupUserDto> users(Long groupId) {
        requireGroup(groupId);
        List<Long> userIds = userGroupRepository.findByGroupId(groupId).stream()
                .map(relation -> relation.getUserId())
                .distinct()
                .toList();
        if (userIds.isEmpty()) {
            return List.of();
        }
        return userRepository.findAllById(userIds).stream()
                .sorted(Comparator.comparing(SysUser::getId))
                .map(GroupUserDto::of)
                .toList();
    }

    //权限分组 4 个写操作使用 @OperationLog（AOP 示范模块），并提供 forAudit / privsForAudit 快照方法
    @OperationLog(action = "GROUP_CREATE", targetType = "GROUP", targetId = "#result.id", after = "#result")
    @Transactional
    public GroupDto create(GroupRequest request) {
        String code = request.code().trim().toUpperCase();
        if (groupRepository.existsByCode(code)) {
            throw new BusinessException(ErrorCode.GROUP_CODE_EXISTS);
        }
        SysGroup group = new SysGroup();
        apply(group, request, code);
        group = groupRepository.save(group);
        return toDto(group);
    }

    @OperationLog(action = "GROUP_UPDATE", targetType = "GROUP", targetId = "#id",
            before = "@groupService.forAudit(#id)", after = "#result")
    @Transactional
    public GroupDto update(Long id, GroupRequest request) {
        SysGroup group = requireGroup(id);
        String code = request.code().trim().toUpperCase();
        if (!code.equals(group.getCode()) && groupRepository.existsByCode(code)) {
            throw new BusinessException(ErrorCode.GROUP_CODE_EXISTS);
        }
        apply(group, request, code);
        group = groupRepository.save(group);
        // Data scope / limited changes affect every member's effective permissions.
        userRepository.bumpPrivVersionByGroupId(id);
        permissionService.evictAll();
        return toDto(group);
    }

    @OperationLog(action = "GROUP_DISABLE", targetType = "GROUP", targetId = "#id",
            before = "@groupService.forAudit(#id)", after = "@groupService.forAudit(#id)")
    @Transactional
    public void disable(Long id) {
        SysGroup group = requireGroup(id);
        if (userGroupRepository.countByGroupId(id) > 0) {
            throw new BusinessException(ErrorCode.GROUP_HAS_USERS);
        }
        group.setStatus("DISABLED");
        groupRepository.save(group);
        permissionService.evictAll();
    }

    @OperationLog(action = "GROUP_ASSIGN_PRIV", targetType = "GROUP", targetId = "#groupId",
            before = "@groupService.privsForAudit(#groupId)", after = "@groupService.privsForAudit(#groupId)")
    @Transactional
    public void assignPrivs(Long groupId, List<Long> privIds) {
        requireGroup(groupId);
        List<Long> distinct = privIds == null ? List.of() : privIds.stream().distinct().toList();
        if (!distinct.isEmpty()) {
            List<SysPriv> privs = privRepository.findByIdIn(distinct);
            long active = privs.stream().filter(p -> "ACTIVE".equals(p.getStatus())).count();
            if (privs.size() != distinct.size() || active != distinct.size()) {
                throw new BusinessException(ErrorCode.PRIV_NOT_FOUND, "存在未注册或已废弃的权限点");
            }
        }
        groupPrivRepository.deleteByGroupId(groupId);
        groupPrivRepository.flush();
        Set<Long> unique = new HashSet<>(distinct);
        for (Long privId : unique) {
            SysGroupPriv relation = new SysGroupPriv();
            relation.setGroupId(groupId);
            relation.setPrivId(privId);
            groupPrivRepository.save(relation);
        }
        userRepository.bumpPrivVersionByGroupId(groupId);
        permissionService.evictAll();
    }

    /** 操作日志切面用：获取分组变更前后的快照 */
    @Transactional(readOnly = true)
    public GroupDto forAudit(Long id) {
        return toDto(requireGroup(id));
    }

    /** 操作日志切面用：获取分组权限变更前后的快照 */
    @Transactional(readOnly = true)
    public Map<String, Object> privsForAudit(Long groupId) {
        SysGroup group = requireGroup(groupId);
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("privIds", groupPrivRepository.findPrivIdsByGroupId(groupId));
        snapshot.put("groupCode", group.getCode());
        return snapshot;
    }

    private void apply(SysGroup group, GroupRequest request, String code) {
        String scope = request.scopeType() == null || request.scopeType().isBlank()
                ? "GLOBAL" : request.scopeType().trim();
        long scopeId = request.scopeId() == null ? 0L : request.scopeId();
        // 已存在的历史范围允许原样保存，新增或修改时只接受系统支持的全局范围。
        boolean unchanged = group.getId() != null && scope.equals(group.getScopeType())
                && Long.valueOf(scopeId).equals(group.getScopeId());
        if (!unchanged && (!"GLOBAL".equals(scope) || scopeId != 0L)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "当前仅支持全局范围，编号必须为 0");
        }
        group.setCode(code);
        group.setName(request.name().trim());
        group.setDescription(blankToNull(request.description()));
        // 兼容旧字段：角色标签不再对外展示/编辑，职位以 sys_user.position 为准
        if (group.getId() == null && code.length() <= 32) {
            group.setRole(code);
        }
        group.setDataScope(request.dataScope() == null ? "SELF" : request.dataScope());
        group.setLimited(Boolean.TRUE.equals(request.limited()));
        group.setScopeType(scope);
        group.setScopeId(scopeId);
        group.setSort(request.sort() == null ? 0 : request.sort());
        if (group.getStatus() == null) {
            group.setStatus("ACTIVE");
        }
    }

    private SysGroup requireGroup(Long id) {
        return groupRepository.findById(id).orElseThrow(() -> new BusinessException(ErrorCode.GROUP_NOT_FOUND));
    }

    private GroupDto toDto(SysGroup group) {
        return GroupDto.of(group, userGroupRepository.countByGroupId(group.getId()));
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
