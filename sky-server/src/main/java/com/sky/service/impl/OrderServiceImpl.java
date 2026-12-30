package com.sky.service.impl;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.sky.constant.MessageConstant;
import com.sky.context.BaseContext;
import com.sky.dto.*;
import com.sky.entity.*;
import com.sky.exception.AddressBookBusinessException;
import com.sky.exception.OrderBusinessException;
import com.sky.exception.ShoppingCartBusinessException;
import com.sky.mapper.*;
import com.sky.result.PageResult;
import com.sky.service.OrderService;
import com.sky.utils.WeChatPayUtil;
import com.sky.vo.OrderPaymentVO;
import com.sky.vo.OrderStatisticsVO;
import com.sky.vo.OrderSubmitVO;
import com.sky.vo.OrderVO;
import com.sky.websocket.WebSocketServer;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class OrderServiceImpl implements OrderService {

    @Autowired
    private OrderMapper orderMapper;
    @Autowired
    private OrderDetailMapper orderDetailMapper;
    @Autowired
    private AddressBookMapper addressBookMapper;
    @Autowired
    private ShoppingCartMapper shoppingCartMapper;
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private WeChatPayUtil weChatPayUtil;
    @Autowired
    private WebSocketServer webSocketServer;

    /**
     * 用户下单
     * @param ordersSubmitDTO
     * @return
     */
    @Transactional
    @Override
    public OrderSubmitVO submitOrder(OrdersSubmitDTO ordersSubmitDTO) {

        //1.处理各种业务异常(地址为空/购物车为空)
        //判断地址是否为空
        AddressBook addressBook = addressBookMapper.getById(ordersSubmitDTO.getAddressBookId());
        if (addressBook == null){
            throw new AddressBookBusinessException(MessageConstant.ADDRESS_BOOK_IS_NULL);
        }

        //判断购物车是否为空
        ShoppingCart shoppingCart = new ShoppingCart();
        Long userId = BaseContext.getCurrentId();
        shoppingCart.setUserId(userId);
        List<ShoppingCart> list = shoppingCartMapper.list(shoppingCart);
        if (list == null || list.isEmpty()){
            throw new ShoppingCartBusinessException(MessageConstant.SHOPPING_CART_IS_NULL);
        }

        //2.往订单表里插入一条数据
        Orders orders = new Orders();
        BeanUtils.copyProperties(ordersSubmitDTO,orders);
        orders.setConsignee(addressBook.getConsignee()); //设置收货人
        orders.setPayStatus(Orders.UN_PAID); //设置支付状态为未支付
        orders.setOrderTime(LocalDateTime.now()); //设置下单时间
        orders.setNumber(String.valueOf(System.currentTimeMillis())); //设置订单号为当前时间
        orders.setPhone(addressBook.getPhone()); //设置手机号
        orders.setUserId(userId); //设置当前用户id
        orders.setStatus(Orders.PENDING_PAYMENT); //设置订单状态
        String address = addressBook.getProvinceName() + addressBook.getCityName() + addressBook.getDistrictName() + addressBook.getDetail();
        orders.setAddress(address); //设置地址

        orderMapper.insert(orders);

        //3.往订单明细表里插入n条数据
        List<OrderDetail> orderDetailList = new ArrayList<>();
        for (ShoppingCart sc : list){
            OrderDetail orderDetail = new OrderDetail();
            BeanUtils.copyProperties(sc,orderDetail);
            orderDetail.setOrderId(orders.getId());
            orderDetailList.add(orderDetail);
        }
        orderDetailMapper.insertBatch(orderDetailList);

        //4.清空购物车
        shoppingCartMapper.clean(userId);

        //5.封装返回对象
        OrderSubmitVO orderSubmitVO = OrderSubmitVO.builder()
                .id(orders.getId())
                .orderAmount(orders.getAmount())
                .orderNumber(orders.getNumber())
                .orderTime(orders.getOrderTime())
                .build();
        return orderSubmitVO;
    }

    /**
     * 订单支付
     *
     * @param ordersPaymentDTO
     * @return
     */
    public OrderPaymentVO payment(OrdersPaymentDTO ordersPaymentDTO) throws Exception {
        // 当前登录用户id
        Long userId = BaseContext.getCurrentId();
        User user = userMapper.getById(userId);

        //调用微信支付接口，生成预支付交易单
         /*JSONObject jsonObject = weChatPayUtil.pay(
                ordersPaymentDTO.getOrderNumber(), //商户订单号
                new BigDecimal(0.01), //支付金额，单位 元
                "苍穹外卖订单", //商品描述
                user.getOpenid() //微信用户的openid
        );
*/
        JSONObject jsonObject = new JSONObject();

        if (jsonObject.getString("code") != null && jsonObject.getString("code").equals("ORDERPAID")) {
            throw new OrderBusinessException("该订单已支付");
        }

        OrderPaymentVO vo = jsonObject.toJavaObject(OrderPaymentVO.class);
        vo.setPackageStr(jsonObject.getString("package"));

        //修改订单状态
        String content = ordersPaymentDTO.getOrderNumber(); //订单号
        Orders orders = orderMapper.getByNumber(content);
        orders.setStatus(Orders.TO_BE_CONFIRMED); //待接单
        orders.setPayStatus(Orders.PAID); //已支付
        orders.setPayMethod(1); //支付方式 1微信
        orders.setCheckoutTime(LocalDateTime.now()); //结账时间
        orderMapper.update(orders);

        //通过websocket向商家客户端发送来单提醒
        Map map = new HashMap();
        map.put("type",1); //type为1表示来单提醒
        map.put("content","订单号:" + content); //订单号
        map.put("orderId",orders.getId());
        String json = JSON.toJSONString(map);

        webSocketServer.sendToAllClient(json);

        return vo;
    }

    /**
     * 支付成功，修改订单状态
     *
     * @param outTradeNo
     */
    public void paySuccess(String outTradeNo) {

        // 根据订单号查询订单
        Orders ordersDB = orderMapper.getByNumber(outTradeNo);

        // 根据订单id更新订单的状态、支付方式、支付状态、结账时间
        Orders orders = Orders.builder()
                .id(ordersDB.getId())
                .status(Orders.TO_BE_CONFIRMED)
                .payStatus(Orders.PAID)
                .checkoutTime(LocalDateTime.now())
                .build();

        orderMapper.update(orders);
    }

    /**
     * 历史订单查询
     * @param ordersPageQueryDTO
     * @return
     */
    @Override
    public PageResult queryHistory(OrdersPageQueryDTO ordersPageQueryDTO) {
        //1.设置分页参数
        PageHelper.startPage(ordersPageQueryDTO.getPage(),ordersPageQueryDTO.getPageSize());
        ordersPageQueryDTO.setUserId(BaseContext.getCurrentId());

        //2.分页查询
        Page<Orders> page = orderMapper.pageQuery(ordersPageQueryDTO);

        //3.根据订单id查询订单详情表
        List<OrderVO> list = new ArrayList<>();

        if (page != null && page.getTotal() > 0) {

            for (Orders orders : page) {
                Long orderId = orders.getId(); //获取订单id
                List<OrderDetail> orderDetailList = orderDetailMapper.queryByOrderId(orderId);

                OrderVO orderVO = new OrderVO();
                BeanUtils.copyProperties(orders, orderVO);
                orderVO.setOrderDetailList(orderDetailList);
                list.add(orderVO);
            }
        }
        return new PageResult(page.getTotal(),list);
    }

    /**
     * 查询订单详情
     * @param id
     * @return
     */
    @Override
    public OrderVO queryOrderDetails(Long id) {
        //1.根据订单id查询订单表,获得一条订单数据
        Orders orders = orderMapper.queryByOrderId(id);

        if (orders == null){
            throw new OrderBusinessException(MessageConstant.ORDER_NOT_FOUND);
        }

        //用户校验(判断当前用户是否是订单的主人)
        /*Long userId = orders.getUserId();
        Long currentId = BaseContext.getCurrentId();
        if (!userId.equals(currentId)){
            throw new BaseException("订单归属错误!");
        }*/
        //2.根据订单id查询订单明细表,获得多条订单详细数据
        List<OrderDetail> orderDetailList = orderDetailMapper.queryByOrderId(id);

        //3.封装数据
        OrderVO orderVO = new OrderVO();
        BeanUtils.copyProperties(orders,orderVO);
        orderVO.setOrderDetailList(orderDetailList);

        return orderVO;
    }

    /**
     * 取消订单
     * @param id
     */
    @Override
    public void cancelOrderUser(Long id) throws Exception {
        Orders orders = orderMapper.queryByOrderId(id);

        //校验订单是否存在
        if (orders == null){
            throw new OrderBusinessException(MessageConstant.ORDER_NOT_FOUND);
        }

        int status = orders.getStatus();
        if (status > 2){
            throw new OrderBusinessException(MessageConstant.ORDER_STATUS_ERROR);
        }

        if (status == Orders.TO_BE_CONFIRMED){ //商家未接单需要退款
           /* weChatPayUtil.refund(
                    orders.getNumber(), //商户订单号
                    orders.getNumber(), //商户退款单号
                    new BigDecimal(0.01),//退款金额，单位 元
                    new BigDecimal(0.01));//原订单金额*/

            //支付状态修改为 退款
            orders.setPayStatus(Orders.REFUND);
        }

        orders.setCancelReason("用户取消");
        orders.setCancelTime(LocalDateTime.now());
        orders.setStatus(Orders.CANCELLED);
        orderMapper.update(orders);
    }

    /**
     * 再来一单
     * @param id
     */
    @Override
    public void anotherOrder(Long id) {
        //1.根据订单id查询订单明细表
        List<OrderDetail> orderDetailList = orderDetailMapper.queryByOrderId(id);

        orderDetailList.forEach((o) ->{
            ShoppingCart shoppingCart = new ShoppingCart();
            BeanUtils.copyProperties(o,shoppingCart);
            shoppingCart.setUserId(BaseContext.getCurrentId());
            shoppingCart.setCreateTime(LocalDateTime.now());

            //2.向购物车表插入数据
            shoppingCartMapper.insert(shoppingCart);
        });

    }

    /**
     * 订单搜索
     * @param ordersPageQueryDTO
     * @return
     */
    @Override
    public PageResult orderSearch(OrdersPageQueryDTO ordersPageQueryDTO) {
        PageHelper.startPage(ordersPageQueryDTO.getPage(),ordersPageQueryDTO.getPageSize());
        Page<Orders> page = orderMapper.pageQuery(ordersPageQueryDTO);

        List<OrderVO> orderVOList = new ArrayList<>();

        page.forEach((orders -> {
            String orderDishes = getOrderDish(orders);
            OrderVO orderVO = new OrderVO();
            BeanUtils.copyProperties(orders,orderVO);
            orderVO.setOrderDishes(orderDishes);
            orderVOList.add(orderVO);
        }));
        return new PageResult(page.getTotal(),orderVOList);
    }

    /**
     * 根据订单id查询订单菜品信息
     * @param orders
     * @return
     */
    private String getOrderDish(Orders orders){
        List<OrderDetail> list = orderDetailMapper.queryByOrderId(orders.getId());
        List<String> orderDishList = list.stream().map(x -> {
            String orderDish = x.getName() + "*" + x.getNumber() + ";";
            return orderDish;
        }).collect(Collectors.toList());

        return String.join("",orderDishList);
    }

    /**
     * 各个订单状态数量统计
     * @return
     */
    @Override
    public OrderStatisticsVO statistics() {
        Integer toBeConfirmed = orderMapper.countByStatus(Orders.TO_BE_CONFIRMED); //待接单
        Integer confirmed = orderMapper.countByStatus(Orders.CONFIRMED); //待派送
        Integer deliveryInProgress = orderMapper.countByStatus(Orders.DELIVERY_IN_PROGRESS); //派送中
        OrderStatisticsVO orderStatisticsVO = new OrderStatisticsVO();

        orderStatisticsVO.setConfirmed(confirmed);
        orderStatisticsVO.setDeliveryInProgress(deliveryInProgress);
        orderStatisticsVO.setToBeConfirmed(toBeConfirmed);

        return orderStatisticsVO;
    }

    /**
     * 接单
     * @param id
     */
    @Override
    public void takeOrders(Long id) {
        Orders orders = new Orders();
        orders.setStatus(Orders.CONFIRMED);
        orders.setId(id);
        orderMapper.update(orders);
    }

    /**
     * 拒单
     * @param ordersRejectionDTO
     */
    @Override
    public void rejectOrders(OrdersRejectionDTO ordersRejectionDTO) {
        Orders orders = new Orders();
        Long orderId = ordersRejectionDTO.getId();

        orders.setId(orderId);
        orders.setRejectionReason(ordersRejectionDTO.getRejectionReason());
        orders.setStatus(Orders.CANCELLED);
        orders.setCancelReason("商家拒单");
        orders.setCancelTime(LocalDateTime.now());

        //查询订单支付状态，如果为已支付就要退款
        Orders o = orderMapper.queryByOrderId(orderId);
        Integer payStatus = o.getPayStatus();
        if (payStatus.equals(Orders.PAID)){
            orders.setPayStatus(Orders.REFUND); //设置支付状态为退款
        }

        orderMapper.update(orders);
    }

    /**
     * 取消订单
     * @param ordersCancelDTO
     */
    @Override
    public void cancelOrderAdmin(OrdersCancelDTO ordersCancelDTO) {
        Long orderId = ordersCancelDTO.getId();
        Orders orders = new Orders();
        orders.setId(orderId);
        orders.setCancelReason(ordersCancelDTO.getCancelReason());
        orders.setCancelTime(LocalDateTime.now());
        orders.setStatus(Orders.CANCELLED);

        Orders o = orderMapper.queryByOrderId(orderId);
        Integer payStatus = o.getPayStatus();
        if (payStatus.equals(Orders.PAID)){
            orders.setPayStatus(Orders.REFUND);
        }

        orderMapper.update(orders);
    }

    /**
     * 派送订单
     * @param id
     */
    @Override
    public void deliveryOrders(Long id) {
        Orders orders = new Orders();
        orders.setId(id);
        orders.setStatus(Orders.DELIVERY_IN_PROGRESS);
        orderMapper.update(orders);
    }

    /**
     * 完成订单
     * @param id
     */
    @Override
    public void completeOrders(Long id) {
        Orders orders = new Orders();
        orders.setId(id);
        orders.setStatus(Orders.COMPLETED);
        orders.setDeliveryTime(LocalDateTime.now());
        orderMapper.update(orders);
    }

    /**
     * 用户催单
     * @param id
     */
    @Override
    public void reminder(Long id) {
        Orders orders = orderMapper.queryByOrderId(id);
        //校验订单是否存在
        if (orders == null){
            throw new OrderBusinessException(MessageConstant.ORDER_NOT_FOUND);
        }

        Map map = new HashMap();
        map.put("type",2); //2表示用户催单
        map.put("content","订单号:" + orders.getNumber());
        map.put("orderId",orders.getId());
        String json = JSON.toJSONString(map);

        webSocketServer.sendToAllClient(json);
    }
}


