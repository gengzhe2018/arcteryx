
始祖鸟 arcteryx
架构:
前后端分离
前端 vue3 + vite
后端 springboot java
mysql + mybatis-plus
maven项目
功能：
1 爬虫或其他方式，感知到官网新品的投放
2 对新品进行后端程序发送http请求购买，
这个请求涉及一些入参，如ip 账号密码等 指纹识别 验证码等
发送请求需要从资源池中获取账号密码 ip 验证码等参数
3 购买成功后，将结果返回给前端，前端进行展示；
4 前端页面设计主要是管理账号密码、ip、验证码等参数，以及购买结果展示，先简单设计再进行迭代；
5 后端涉及ip池等参数使用redis实现，避免过多与db交互，
举个场景，前端页面录入ip ，写进db，同步到redis， 购物使用该ip，计数+1 ， 每5分钟做一次数据落库，即同步到db，该ip使用计数情况；

数据库：arcteryx
用户名 root
密码   12345678
1 所有表都需要增加common注释
2 表命名 所有表均以arcteryx_开头，主键id自增，create_time，update_time 标准字段；
设计以下表：
arcteryx_pool_ip    ip池资源表
arcteryx_pool_users  用户池资源表
arcteryx_products 产品表




  

