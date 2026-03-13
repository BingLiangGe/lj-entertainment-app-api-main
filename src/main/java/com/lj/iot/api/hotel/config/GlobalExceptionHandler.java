package com.lj.iot.api.hotel.config;

import com.alibaba.fastjson.JSONObject;
import com.lj.iot.common.base.exception.CommonException;
import com.lj.iot.common.base.vo.CommonResultVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;

import java.util.HashMap;
import java.util.Map;

/**
 * @author ykl
 * @since 2023/10/16
 */
@ControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ResponseBody
    @ResponseStatus(HttpStatus.OK)
    @ExceptionHandler(CommonException.class)
    public CommonResultVo bizExceptionHander(CommonException e) {
        return CommonResultVo.INSTANCE(e.getCode(), e.getMessage());
    }

    @ResponseBody
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    @ExceptionHandler(Exception.class)
    public CommonResultVo exceptionHandler(Exception e) {

        if (e instanceof MethodArgumentNotValidException) {
            // 参数检验异常
            MethodArgumentNotValidException methodArgumentNotValidException = (MethodArgumentNotValidException) e;
            Map<String, String> map = new HashMap<>();
            BindingResult result = methodArgumentNotValidException.getBindingResult();
            result.getFieldErrors().forEach((item) -> {
                String message = item.getDefaultMessage();
                String field = item.getField();
                map.put(field, message);
            });
            log.error("数据校验出现错误：", e);
            return CommonResultVo.INSTANCE(400, JSONObject.toJSONString(map));

        } else if (e instanceof HttpRequestMethodNotSupportedException) {
            log.error("请求方法错误：", e);
            return CommonResultVo.INSTANCE(400, "请求方法不正确");
        } else if (e instanceof MissingServletRequestParameterException) {
            log.error("请求参数缺失：", e);
            MissingServletRequestParameterException ex = (MissingServletRequestParameterException) e;
            return CommonResultVo.INSTANCE(400, "请求参数缺少: " + ex.getParameterName());
        } else if (e instanceof MethodArgumentTypeMismatchException) {
            log.error("请求参数类型错误：", e);
            MethodArgumentTypeMismatchException ex = (MethodArgumentTypeMismatchException) e;
            return CommonResultVo.INSTANCE(400, "请求参数类型不正确：" + ex.getName());
        } else if (e instanceof NoHandlerFoundException) {
            NoHandlerFoundException ex = (NoHandlerFoundException) e;
            log.error("请求地址不存在：", e);
            return CommonResultVo.INSTANCE(404, ex.getRequestURL());
        } else if (e instanceof BindException) {
            log.error("参数校验异常：", e);
            BindException ex = (BindException) e;
            Map<String, String> map = new HashMap<>();
            BindingResult result = ex.getBindingResult();
            result.getFieldErrors().forEach((item) -> {
                String message = item.getDefaultMessage();
                String field = item.getField();
                map.put(field, message);
            });
            return CommonResultVo.INSTANCE(400, JSONObject.toJSONString(map));
        } else if (e instanceof HttpMessageNotReadableException) {
            log.error("参数格式校验异常：", e);
            HttpMessageNotReadableException ex = (HttpMessageNotReadableException) e;
            return CommonResultVo.INSTANCE(400, "参数格式错误:" +ex.getLocalizedMessage());
        } else {
            e.printStackTrace();
            //如果是系统的异常，比如空指针这些异常
            return CommonResultVo.INSTANCE(550, "业务接口异常"+e.getMessage());
            //return CommonResultVo.INSTANCE(550, "业务接口异常");
        }
    }
}
