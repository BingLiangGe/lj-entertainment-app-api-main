package com.lj.iot.biz.db.smart.entity;

import java.io.Serializable;
import java.util.ArrayList;

/**
 * <p>
 *
 * </p>
 *
 * @author xm
 * @since 2023-02-24
 */

public class FindSystemMessages implements Serializable {


    private String time;
    private int type;
    private ArrayList<SystemMessages> data;

    public int getType() {
        return type;
    }

    public void setType(int type) {
        this.type = type;
    }

    public String getTime() {
        return time;
    }

    public void setTime(String time) {
        this.time = time;
    }

    public ArrayList<SystemMessages> getData() {
        return data;
    }

    public void setData(ArrayList<SystemMessages> data) {
        this.data = data;
    }
}
