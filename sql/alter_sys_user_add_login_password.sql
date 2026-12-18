-- sys_user 增加初始账号密码列：codeLogin 传手机号时生成，随机 6 位数字，用于展示返回给前端
ALTER TABLE `sys_user`
  ADD COLUMN `login_password` varchar(20) DEFAULT NULL COMMENT '账号密码登录初始密码（明文，仅展示）' AFTER `password`;
