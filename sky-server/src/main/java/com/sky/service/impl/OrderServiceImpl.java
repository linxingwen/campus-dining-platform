package com.sky.service.impl;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.sky.constant.MessageConstant;
import com.sky.context.BaseContext;
import com.sky.controller.admin.ShopController;
import com.sky.dto.*;
import com.sky.entity.AddressBook;
import com.sky.entity.OrderDetail;
import com.sky.entity.Orders;
import com.sky.entity.ShoppingCart;
import com.sky.exception.AddressBookBusinessException;
import com.sky.exception.OrderBusinessException;
import com.sky.exception.ShoppingCartBusinessException;
import com.sky.mapper.AddressBookMapper;
import com.sky.mapper.OrderDetailMapper;
import com.sky.mapper.OrderMapper;
import com.sky.mapper.ShoppingCartMapper;
import com.sky.properties.BaiduProperties;
import com.sky.result.PageResult;
import com.sky.service.OrderService;
import com.sky.service.ShoppingCartService;
import com.sky.utils.HttpClientUtil;
import com.sky.vo.OrderPaymentVO;
import com.sky.vo.OrderStatisticsVO;
import com.sky.vo.OrderSubmitVO;
import com.sky.vo.OrderVO;
import com.sky.websocket.WebSocketServer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @author jinx
 * @date 2026/4/10
 */
@Service
@Slf4j
@Transactional
public class OrderServiceImpl implements OrderService {

    @Autowired
    private OrderMapper orderMapper;
    @Autowired
    private OrderDetailMapper orderDetailMapper;
    @Autowired
    private ShoppingCartMapper shoppingCartMapper;
    @Autowired
    private AddressBookMapper addressBookMapper;
    @Autowired
    private ShoppingCartService shoppingCartService;
    @Autowired
    private RedisTemplate redisTemplate;
    @Autowired
    private BaiduProperties baiduProperties;
    @Autowired
    private WebSocketServer webSocketServer;

    @Value("${sky.shop.address}")
    private String shopAddress;




    @Override
    @Transactional
    public OrderSubmitVO submitOrder(OrdersSubmitDTO ordersSubmitDTO) {
        // 1. 校验营业状态
        String shopStatus = (String) redisTemplate.opsForValue().get(ShopController.KEY);
        if (shopStatus == null || !shopStatus.equals("1")) {
            throw new OrderBusinessException("店铺已打烊，无法下单");
        }
        Long userId = BaseContext.getCurrentId();

        ShoppingCart shoppingCart = ShoppingCart.builder()
                .userId(userId)
                .build();
        List<ShoppingCart>  shoppingCartList = shoppingCartMapper.list(shoppingCart);

        if (shoppingCartList == null || shoppingCartList.isEmpty()) {
            throw new ShoppingCartBusinessException(MessageConstant.SHOPPING_CART_IS_NULL);
        }

        Long addressBookId = ordersSubmitDTO.getAddressBookId();
        AddressBook addressBook = addressBookMapper.getById(addressBookId);

        if (addressBook == null) {
            throw new AddressBookBusinessException(MessageConstant.ADDRESS_BOOK_IS_NULL);
        }

        String userName = addressBook.getConsignee();     // 收货人姓名
        String phone = addressBook.getPhone();            // 手机号
        String address = addressBook.getDetail();         // 详细地址
        String consignee = addressBook.getConsignee();    // 收货人

        // 校验配送范围是否超出 5 公里
        checkOutOfRange(address);

        String orderNumber = UUID.randomUUID().toString().replace("-", "");

        BigDecimal orderAmount = BigDecimal.ZERO;
        for (ShoppingCart cart : shoppingCartList) {
            orderAmount = orderAmount.add(cart.getAmount().multiply(new
                    BigDecimal(cart.getNumber())));
        }
        orderAmount = orderAmount.add(new
                BigDecimal(ordersSubmitDTO.getPackAmount()));

        Orders orders = Orders.builder()
                .number(orderNumber)
                .status(Orders.PENDING_PAYMENT)           // 待付款
                .userId(userId)
                .addressBookId(addressBookId)
                .orderTime(LocalDateTime.now())
                .payMethod(ordersSubmitDTO.getPayMethod())
                .payStatus(Orders.UN_PAID)                // 未支付
                .amount(orderAmount)
                .remark(ordersSubmitDTO.getRemark())
                .userName(userName)
                .phone(phone)
                .address(address)
                .consignee(consignee)

                .estimatedDeliveryTime(ordersSubmitDTO.getEstimatedDeliveryTime())
                .deliveryStatus(ordersSubmitDTO.getDeliveryStatus())
                .packAmount(ordersSubmitDTO.getPackAmount())
                .tablewareNumber(ordersSubmitDTO.getTablewareNumber())
                .tablewareStatus(ordersSubmitDTO.getTablewareStatus())
                .build();

        orderMapper.insert(orders);
        for (ShoppingCart cart : shoppingCartList) {
            OrderDetail orderDetail = OrderDetail.builder()
                    .orderId(orders.getId())
                    .dishId(cart.getDishId())
                    .setmealId(cart.getSetmealId())
                    .name(cart.getName())
                    .image(cart.getImage())
                    .amount(cart.getAmount())
                    .number(cart.getNumber())
                    .build();
            orderDetailMapper.insert(orderDetail);
        }
        shoppingCartMapper.cleanShoppingCart(userId);

        OrderSubmitVO vo = OrderSubmitVO.builder()
                .id(orders.getId())
                .orderNumber(orderNumber)
                .orderAmount(orderAmount)
                .orderTime(orders.getOrderTime())
                .build();

        return vo;

    }

    @Override
    public OrderPaymentVO payment(OrdersPaymentDTO ordersPaymentDTO) {

        // 模拟微信支付成功，返回模拟的支付参数
        // 真实场景需要调用 weChatPayUtil.pay() 发起真实微信支付

        // 直接更新订单状态为待接单（模拟支付成功）
        paySuccess(ordersPaymentDTO.getOrderNumber());

        JSONObject jsonObject = new JSONObject();
        jsonObject.put("timeStamp", String.valueOf(System.currentTimeMillis() / 1000));
        jsonObject.put("nonceStr", UUID.randomUUID().toString().replace("-", ""));
        jsonObject.put("packageStr", "simulated_package");
        jsonObject.put("signType", "MD5");
        jsonObject.put("paySign", "simulated_sign");

        return OrderPaymentVO.builder()
                .timeStamp(jsonObject.getString("timeStamp"))
                .nonceStr(jsonObject.getString("nonceStr"))
                .packageStr(jsonObject.getString("packageStr"))
                .signType(jsonObject.getString("signType"))
                .paySign(jsonObject.getString("paySign"))
                .build();
    }

    @Override
    public void paySuccess(String orderNumber) {


        // 1. 先根据订单号查询订单
        Orders orders = orderMapper.getByOrderNumber(orderNumber);



        // 2. 更新订单状态为待接单
        Orders updateOrders = Orders.builder()
                .status(Orders.TO_BE_CONFIRMED)
                .payStatus(Orders.PAID)
                .checkoutTime(LocalDateTime.now())
                .build();

        orderMapper.update(updateOrders);
        log.info("订单支付成功，订单号：{}", orderNumber);

        // 3. 通过 websocket 向客户端浏览器推送消息
        Map<String, Object> map = new HashMap<>();
        map.put("type", 1);
        map.put("orderId", orders.getId());           // 使用查询到的订单 ID
        map.put("content", "订单号：" + orderNumber);  // 字符串拼接
        String json = JSON.toJSONString(map);

        webSocketServer.sendToAllClient(json);


    }

    /**
     * 检查客户的收货地址是否超出配送范围
     * @param address 收货地址
     */
    private void checkOutOfRange(String address) {
        Map<String, String> map = new HashMap<>();
        map.put("address", shopAddress);
        map.put("output", "json");
        map.put("ak", baiduProperties.getAk());

        // 获取店铺的经纬度坐标
        String shopCoordinate = HttpClientUtil.doGet("https://api.map.baidu.com/geocoding/v3", map);
        log.info("店铺地址解析结果：{}", shopCoordinate);

        JSONObject jsonObject = JSONObject.parseObject(shopCoordinate);
        if (!jsonObject.getString("status").equals("0")) {
            log.error("店铺地址解析失败，status={}", jsonObject.getString("status"));
            throw new OrderBusinessException("店铺地址解析失败");
        }

        // 数据解析
        JSONObject location = jsonObject.getJSONObject("result").getJSONObject("location");
        String lat = location.getString("lat");
        String lng = location.getString("lng");
        // 店铺经纬度坐标
        String shopLngLat = lat + "," + lng;

        map.put("address", address);
        // 获取用户收货地址的经纬度坐标
        String userCoordinate = HttpClientUtil.doGet("https://api.map.baidu.com/geocoding/v3", map);
        log.info("收货地址解析结果：{}", userCoordinate);

        jsonObject = JSONObject.parseObject(userCoordinate);
        if (!jsonObject.getString("status").equals("0")) {
            log.error("收货地址解析失败，status={}, address={}", jsonObject.getString("status"), address);
            throw new OrderBusinessException("收货地址解析失败");
        }

        // 数据解析
        location = jsonObject.getJSONObject("result").getJSONObject("location");
        lat = location.getString("lat");
        lng = location.getString("lng");
        // 用户收货地址经纬度坐标
        String userLngLat = lat + "," + lng;

        map.put("origin", shopLngLat);
        map.put("destination", userLngLat);
        map.put("steps_info", "0");

        // 路线规划
        String json = HttpClientUtil.doGet("https://api.map.baidu.com/directionlite/v1/driving", map);

        jsonObject = JSONObject.parseObject(json);
        if (!jsonObject.getString("status").equals("0")) {
            throw new OrderBusinessException("配送路线规划失败");
        }

        // 数据解析
        JSONObject result = jsonObject.getJSONObject("result");
        JSONArray jsonArray = result.getJSONArray("routes");
        Integer distance = ((JSONObject) jsonArray.get(0)).getInteger("distance");

        if (distance > 5000) {
            // 配送距离超过 5000 米
            throw new OrderBusinessException("超出配送范围");
        }
    }

    @Override
    public PageResult historyOrders(OrdersPageQueryDTO ordersPageQueryDTO) {
        return pageQuery4User(ordersPageQueryDTO.getPage(), ordersPageQueryDTO.getPageSize(), ordersPageQueryDTO.getStatus());
    }

    /**
     * 用户端订单分页查询
     *
     * @param pageNum
     * @param pageSize
     * @param status
     * @return
     */
    @Override
    public PageResult pageQuery4User(int pageNum, int pageSize, Integer status) {
        // 设置分页
        PageHelper.startPage(pageNum, pageSize);

        OrdersPageQueryDTO ordersPageQueryDTO = new OrdersPageQueryDTO();
        ordersPageQueryDTO.setUserId(BaseContext.getCurrentId());
        ordersPageQueryDTO.setStatus(status);

        // 分页条件查询
        Page<Orders> page = orderMapper.pageQuery(ordersPageQueryDTO);

        List<OrderVO> list = new ArrayList();

        // 查询出订单明细，并封装入 OrderVO 进行响应
        if (page != null && page.getTotal() > 0) {
            for (Orders orders : page) {
                Long orderId = orders.getId();// 订单 id

                // 查询订单明细
                List<OrderDetail> orderDetails = orderDetailMapper.getByOrderId(orderId);

                OrderVO orderVO = new OrderVO();
                BeanUtils.copyProperties(orders, orderVO);
                orderVO.setOrderDetailList(orderDetails);

                list.add(orderVO);
            }
        }
        return new PageResult(page.getTotal(), list);
    }

    /**
     * 商家端条件搜索订单
     *
     * @param ordersPageQueryDTO
     * @return
     */
    @Override
    public PageResult conditionSearch(OrdersPageQueryDTO ordersPageQueryDTO) {
        PageHelper.startPage(ordersPageQueryDTO.getPage(), ordersPageQueryDTO.getPageSize());

        Page<Orders> page = orderMapper.pageQuery(ordersPageQueryDTO);

        // 部分订单状态，需要额外返回订单菜品信息，将 Orders 转化为 OrderVO
        List<OrderVO> orderVOList = getOrderVOList(page);

        return new PageResult(page.getTotal(), orderVOList);
    }

    /**
     * 将 Orders 转为 OrderVO，并设置 orderDishes 字段
     * @param page
     * @return
     */
    private List<OrderVO> getOrderVOList(Page<Orders> page) {
        List<OrderVO> orderVOList = new ArrayList<>();

        List<Orders> ordersList = page.getResult();
        if (!CollectionUtils.isEmpty(ordersList)) {
            for (Orders orders : ordersList) {
                OrderVO orderVO = new OrderVO();
                BeanUtils.copyProperties(orders, orderVO);
                String orderDishes = getOrderDishesStr(orders);
                orderVO.setOrderDishes(orderDishes);
                orderVOList.add(orderVO);
            }
        }
        return orderVOList;
    }

    /**
     * 根据订单获取菜品信息字符串
     * @param orders
     * @return
     */
    private String getOrderDishesStr(Orders orders) {
        List<OrderDetail> orderDetailList = orderDetailMapper.getByOrderId(orders.getId());

        List<String> orderDishList = orderDetailList.stream().map(x -> {
            String orderDish = x.getName() + "*" + x.getNumber() + ";";
            return orderDish;
        }).collect(Collectors.toList());

        return String.join("", orderDishList);
    }

    /**
     * 查询订单详情
     * @param id 订单 ID
     * @return 订单详情 VO
     */
    public OrderVO getOrderDetail(Long id) {
        return details(id);
    }

    /**
     * 查询订单详情
     * @param id 订单 ID
     * @return 订单详情 VO
     */
    public OrderVO details(Long id) {
        // 根据 id 查询订单
        Orders orders = orderMapper.getById(id);

        // 查询该订单对应的菜品/套餐明细
        List<OrderDetail> orderDetailList = orderDetailMapper.getByOrderId(orders.getId());

        // 将该订单及其详情封装到 OrderVO 并返回
        OrderVO orderVO = new OrderVO();
        BeanUtils.copyProperties(orders, orderVO);
        orderVO.setOrderDetailList(orderDetailList);

        return orderVO;
    }

    @Override
    public void cancelOrder(Long id) {
        // 1. 查询订单
        Orders orders = orderMapper.getById(id);

        // 2. 校验订单是否存在
        if (orders == null) {
            throw new OrderBusinessException("订单不存在");
        }
        // 3. 校验订单状态（只有待付款或待接单才能取消）
        if (orders.getStatus() != Orders.PENDING_PAYMENT &&
                orders.getStatus() != Orders.TO_BE_CONFIRMED) {
            throw new OrderBusinessException("订单状态错误，不能取消");
        }
        // 4. 更新订单状态为已取消
        Orders cancelOrders = Orders.builder()
                .status(Orders.CANCELLED)
                .cancelReason("用户取消订单")
                .cancelTime(LocalDateTime.now())
                .build();

        orderMapper.update(cancelOrders);
    }

    @Override
    public void repetitionOrder(Long id) {
        // 1. 根据订单 ID 查询订单明细列表
        List<OrderDetail> orderDetailList = orderDetailMapper.getByOrderId(id);

        // 2. 获取当前登录用户 ID
        Long userId = BaseContext.getCurrentId();

        // 3. 遍历明细，添加到购物车
        for (OrderDetail detail : orderDetailList) {
            ShoppingCartDTO shoppingCartDTO = new ShoppingCartDTO();
            shoppingCartDTO.setDishId(detail.getDishId());
            shoppingCartDTO.setSetmealId(detail.getSetmealId());
            shoppingCartDTO.setDishFlavor(detail.getDishFlavor());
            // 调用购物车添加方法
            shoppingCartService.addShoppingCart(shoppingCartDTO);

        }
    }

    @Override
    public PageResult pageQuery(OrdersPageQueryDTO ordersPageQueryDTO) {
        // 商家端分页查询，不需要设置 userId
        PageHelper.startPage(ordersPageQueryDTO.getPage(), ordersPageQueryDTO.getPageSize());
        Page<Orders> page = orderMapper.pageQuery(ordersPageQueryDTO);
        List<OrderVO> orderVOList = getOrderVOList(page);
        return new PageResult(page.getTotal(), orderVOList);
    }

    @Override
    public OrderStatisticsVO statistics() {
        // 1. 查询待接单数量（status=2）
        Map map = new HashMap();
        map.put("status", Orders.TO_BE_CONFIRMED);
        Integer toBeConfirmedCount = orderMapper.countByMap(map);
        log.debug("待接单数量：{}", toBeConfirmedCount);

        // 2. 查询待派送数量（status=3 已接单）
        map.put("status", Orders.CONFIRMED);
        int confirmedCount = orderMapper.countByMap(map);
        log.debug("待派送数量：{}", confirmedCount);

        // 3. 查询派送中数量（status=4）
        map.put("status", Orders.DELIVERY_IN_PROGRESS);
        int deliveryInProgressCount = orderMapper.countByMap(map);
        log.debug("派送中数量：{}", deliveryInProgressCount);

        log.info("订单统计：待接单={}, 待派送={}, 派送中={}",
            toBeConfirmedCount, confirmedCount, deliveryInProgressCount);

        return OrderStatisticsVO.builder()
                .toBeConfirmed(toBeConfirmedCount)
                .confirmed(confirmedCount)
                .deliveryInProgress(deliveryInProgressCount)
                .build();
    }

    @Override
    public void confirm(OrdersConfirmDTO ordersConfirmDTO) {
        // 接单：将订单状态从待接单（2）改为已接单（3）
        Orders orders = Orders.builder()
                .status(Orders.CONFIRMED)
                .checkoutTime(LocalDateTime.now())
                .build();
        orders.setId(ordersConfirmDTO.getId());
        orderMapper.update(orders);
    }

    @Override
    public void rejection(OrdersRejectionDTO ordersRejectionDTO) {
        // 1. 查询订单
        Orders orders = orderMapper.getById(ordersRejectionDTO.getId());

        // 2. 校验订单状态（只有待接单才能拒单）
        if (orders == null || orders.getStatus() != Orders.TO_BE_CONFIRMED) {
            throw new OrderBusinessException("订单状态错误，不能拒单");
        }

        // 3. 更新订单状态为已取消，填充拒单原因
        Orders updateOrders = Orders.builder()
                .status(Orders.CANCELLED)
                .rejectionReason(ordersRejectionDTO.getRejectionReason())
                .cancelTime(LocalDateTime.now())
                .build();
        orderMapper.update(updateOrders);
    }

    @Override
    public void cancelOrder(OrdersCancelDTO ordersCancelDTO) {
        // 1. 查询订单
        Orders orders = orderMapper.getById(ordersCancelDTO.getId());

        // 2. 校验订单是否存在
        if (orders == null) {
            throw new OrderBusinessException("订单不存在");
        }

        // 3. 更新订单状态为已取消
        Orders updateOrders = Orders.builder()
                .status(Orders.CANCELLED)
                .cancelReason(ordersCancelDTO.getCancelReason())
                .cancelTime(LocalDateTime.now())
                .build();
        orderMapper.update(updateOrders);
    }

    @Override
    public void delivery(Long id) {
        // 派送订单：将订单状态从已接单（3）改为派送中（4）
        Orders orders = Orders.builder()
                .status(Orders.DELIVERY_IN_PROGRESS)
                .build();
        orders.setId(id);
        orderMapper.update(orders);
    }

    @Override
    public void complete(Long id) {
        // 完成订单：将订单状态从派送中（4）改为已完成（5）
        Orders orders = Orders.builder()
                .status(Orders.COMPLETED)
                .deliveryTime(LocalDateTime.now())
                .build();
        orders.setId(id);
        orderMapper.update(orders);
    }

    /**
     * 客户催单
     * @param id
     */
    @Override
    public void reminder(Long id) {
        Orders orderDB=orderMapper.getById(id);

        if(orderDB == null){
            throw new OrderBusinessException(MessageConstant.ORDER_STATUS_ERROR);
        }
        Map map =new HashMap();
        map.put("type",2);
        map.put("orderid",id);
        map.put("content","订单号"+orderDB.getNumber());
        webSocketServer.sendToAllClient(JSON.toJSONString(map));
    }
}
