package com.example.demo.dto;

public class YearRow {

	 private int year;
	    private long principal;
	    private long amount;
	    private long gain;

	    public YearRow(int year, long principal, long amount, long gain) {
	        this.year = year;
	        this.principal = principal;
	        this.amount = amount;
	        this.gain = gain;
	    }

	    public int getYear() {
	        return year;
	    }

	    public long getPrincipal() {
	        return principal;
	    }

	    public long getAmount() {
	        return amount;
	    }

	    public long getGain() {
	        return gain;
	    }



}
