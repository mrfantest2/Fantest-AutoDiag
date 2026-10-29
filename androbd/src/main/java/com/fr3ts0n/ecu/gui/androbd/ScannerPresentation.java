package com.fr3ts0n.ecu.gui.androbd;
import java.util.ArrayList;
/** Pure presentation rules: transport presence never proves ECU compatibility. */
final class ScannerPresentation {
 private ScannerPresentation(){}
 static String source(String mode,String medium,boolean connected){
  if("FILE".equals(mode))return "SAVED FILE";
  if("DEMO".equals(mode)||("ONLINE".equals(mode)&&"DEMO".equals(medium)))return "SIMULATED DATA";
  if(!"ONLINE".equals(mode))return "OFFLINE / CACHED";
  return connected?"ADAPTER SESSION":"CONNECTING / NO VEHICLE DATA";
 }
 static boolean canStartDemo(String mode,boolean connected,boolean connecting){
  return "OFFLINE".equals(mode)&&!connected&&!connecting;
 }
 static boolean canSave(String mode,String medium,boolean connected){
  return "ONLINE".equals(mode)&&!"DEMO".equals(medium)&&connected;
 }
 static boolean canSave(String mode,String medium,boolean connected,boolean protocolVerified,boolean ecuResponding){
  return canSave(mode,medium,connected)&&protocolVerified&&ecuResponding;
 }
 static double[][] window(double[] x,double[] y){
  if(x==null||y==null)return new double[][]{new double[0],new double[0]};
  int count=Math.min(x.length,y.length);double newest=Double.NEGATIVE_INFINITY;
  for(int i=0;i<count;i++)if(Double.isFinite(x[i])&&Double.isFinite(y[i]))newest=Math.max(newest,x[i]);
  ArrayList<Integer> indices=new ArrayList<>();
  for(int i=count-1;i>=0&&indices.size()<240;i--)if(Double.isFinite(x[i])&&Double.isFinite(y[i])&&x[i]>=newest-60000)indices.add(i);
  double[][] result=new double[2][indices.size()];
  for(int i=0;i<indices.size();i++){int j=indices.get(indices.size()-1-i);result[0][i]=x[j];result[1][i]=y[j];}
  return result;
 }
}
