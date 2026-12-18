package com.ruoyi.project.system.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Update;

import com.ruoyi.project.system.domain.SysUser;

/**
 * 用户表 数据层
 * 
 * @author ruoyi
 */
public interface SysUserMapper
{
    /**
     * 根据条件分页查询用户列表
     * 
     * @param sysUser 用户信息
     * @return 用户信息集合信息
     */
    public List<SysUser> selectUserList(SysUser sysUser);

    /**
     * 根据条件分页查询未已配用户角色列表
     * 
     * @param user 用户信息
     * @return 用户信息集合信息
     */
    public List<SysUser> selectAllocatedList(SysUser user);

    /**
     * 根据条件分页查询未分配用户角色列表
     * 
     * @param user 用户信息
     * @return 用户信息集合信息
     */
    public List<SysUser> selectUnallocatedList(SysUser user);

    /**
     * 通过用户名查询用户
     * 
     * @param userName 用户名
     * @return 用户对象信息
     */
    public SysUser selectUserByUserName(String userName);

    /**
     * 通过用户ID查询用户
     *
     * @param userId 用户ID
     * @return 用户对象信息
     */
    @Select("select * from sys_user where user_id = #{userId}")
    public SysUser selectUserById(Long userId);

    /**
     * 新增用户信息
     * 
     * @param user 用户信息
     * @return 结果
     */
    @Insert("INSERT INTO sys_user (dept_id, user_name, nick_name, email, phonenumber, sex, avatar, password, login_password, status, del_flag, login_ip, login_date, create_by, create_time, update_by, update_time, remark, openid) VALUES (#{deptId}, #{userName}, #{nickName}, #{email}, #{phonenumber}, #{sex}, #{avatar}, #{password}, #{loginPassword}, #{status}, #{delFlag}, #{loginIp}, #{loginDate}, #{createBy}, #{createTime}, #{updateBy}, #{updateTime}, #{remark}, #{openid})")
    public int insertUser(SysUser user);

    /**
     * 修改用户信息
     * 
     * @param user 用户信息
     * @return 结果
     */
    @Update("UPDATE sys_user SET dept_id = #{deptId}, user_name = #{userName}, nick_name = #{nickName}, email = #{email}, phonenumber = #{phonenumber}, sex = #{sex}, avatar = #{avatar}, password = #{password}, login_password = #{loginPassword}, status = #{status}, del_flag = #{delFlag}, login_ip = #{loginIp}, login_date = #{loginDate}, update_by = #{updateBy}, update_time = #{updateTime}, remark = #{remark}, openid = #{openid} WHERE user_id = #{userId}")
    public int updateUser(SysUser user);

    /**
     * 修改用户头像
     * 
     * @param userName 用户名
     * @param avatar 头像地址
     * @return 结果
     */
    @Update("UPDATE sys_user SET avatar = #{avatar} WHERE user_name = #{userName}")
    public int updateUserAvatar(@Param("userName") String userName, @Param("avatar") String avatar);

    /**
     * 重置用户密码
     * 
     * @param userName 用户名
     * @param password 密码
     * @return 结果
     */
    @Update("UPDATE sys_user SET password = #{password} WHERE user_name = #{userName}")
    public int resetUserPwd(@Param("userName") String userName, @Param("password") String password);

    /**
     * 通过用户ID删除用户
     * 
     * @param userId 用户ID
     * @return 结果
     */
    public int deleteUserById(Long userId);

    /**
     * 批量删除用户信息
     * 
     * @param userIds 需要删除的用户ID
     * @return 结果
     */
    public int deleteUserByIds(Long[] userIds);

    /**
     * 校验用户名称是否唯一
     * 
     * @param userName 用户名称
     * @return 结果
     */
    @Select("SELECT COUNT(*) FROM sys_user WHERE user_name = #{userName}")
    public int checkUserNameUnique(String userName);

    /**
     * 校验手机号码是否唯一
     *
     * @param phonenumber 手机号码
     * @return 结果
     */
    @Select("select * from sys_user where phonenumber = #{phonenumber} limit 1")
    public SysUser checkPhoneUnique(String phonenumber);

    /**
     * 校验email是否唯一
     *
     * @param email 用户邮箱
     * @return 结果
     */
    @Select("select * from sys_user where email = #{email} limit 1")
    public SysUser checkEmailUnique(String email);

    /**
     * 通过openid查询用户
     *
     * @param openid 微信openid
     * @return 用户对象信息
     */
    @Select("select * from sys_user where openid = #{openid} limit 1")
    public SysUser selectUserByOpenid(String openid);

    /**
     * 校验openid是否唯一
     *
     * @param openid 微信openid
     * @return 结果
     */
    @Select("select * from sys_user where openid = #{openid} limit 1")
    public SysUser checkOpenidUnique(String openid);

    /**
     * 查询用户会员信息（麻将支付开通/续期使用）
     */
    @Select("SELECT user_id AS userId, member_vip AS memberVip, vip_create_time AS vipCreateTime, vip_expire_time AS vipExpireTime FROM sys_user WHERE user_id = #{userId}")
    public SysUser selectVipInfoById(Long userId);

    /**
     * 更新用户会员信息，避免通用 updateUser 遗漏会员字段
     */
    @Update("UPDATE sys_user SET member_vip = #{memberVip}, vip_create_time = #{vipCreateTime}, vip_expire_time = #{vipExpireTime}, update_by = #{updateBy}, update_time = #{updateTime} WHERE user_id = #{userId}")
    public int updateVipInfo(SysUser user);

    /**
     * 根据用户账号设置会员
     */
    @Update("UPDATE sys_user SET member_vip = 1 WHERE user_name = #{userName}")
    public int setMembership(String userName);
}
