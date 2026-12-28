import {useEffect,useRef,useState} from "react"
import {AppState,Image,Pressable,SafeAreaView,StyleSheet,Text,View} from "react-native"
import {CameraView,useCameraPermissions} from "expo-camera"
import * as Media from "expo-media-library"
import * as Picker from "expo-image-picker"
import {DeviceMotion} from "expo-sensors"
import {cameraZoom,orientation,opacity} from "./camera"
function Action({label,onPress,selected=false}:{label:string,onPress:()=>void,selected?:boolean}){
return <Pressable accessibilityRole="button" accessibilityState={{selected}} onPress={onPress} style={[css.button,selected&&css.selected]}><Text style={css.text}>{label}</Text></Pressable>
}
export default function App(){
 const [permission,request]=useCameraPermissions()
 const camera=useRef<CameraView>(null)
 const sending=useRef(false)
 const [ready,setReady]=useState(false),[active,setActive]=useState(AppState.currentState==="active")
 const [grid,setGrid]=useState(true),[torch,setTorch]=useState(false),[front,flip]=useState(false)
 const [hud,angle]=useState(""),[status,say]=useState("1×  •  Original capture")
 const [reference,ref]=useState<string>(),[alpha,fade]=useState(0.35)
 const [photo,review]=useState<string>()
 useEffect(()=>{
 const sub=AppState.addEventListener("change",s=>{setActive(s==="active");if(s!=="active"){setReady(false);setTorch(false)}})
 return ()=>sub.remove()
 },[])
 useEffect(()=>{
 if(!active||!permission?.granted||photo)return
 let close=false
 let subscription:{remove():void}|undefined
 DeviceMotion.requestPermissionsAsync().then(p=>{
 if(close||!p.granted)return
 DeviceMotion.setUpdateInterval(150)
 subscription=DeviceMotion.addListener(({rotation})=>{
 if(!rotation)return
 const a=orientation(rotation.beta,rotation.gamma,rotation.alpha)
 angle("Yaw "+a.yaw+"°    Pitch "+a.pitch+"°    Roll "+a.roll+"°")
 })
 }).catch(()=>angle("Angles unavailable"))
 return ()=>{close=true;subscription?.remove()}
 },[active,permission?.granted,photo])
 async function choose(){
 try{
 const pick=await Picker.launchImageLibraryAsync({mediaTypes:["images"],quality:1})
 if(!pick.canceled)ref(pick.assets[0].uri)
 }catch{say("Could not open reference")}
 }
 async function shoot(){
 if(!camera.current||!ready||sending.current)return
 sending.current=true
 try{
 const allowed=await Media.requestPermissionsAsync(true)
 if(!allowed.granted){say("Allow saving to Photos first");return}
 if(!camera.current)return
 say("Capturing…")
 const raw=await camera.current.takePictureAsync({quality:1,exif:true,skipProcessing:false})
 if(!raw)throw Error("Capture unavailable")
 await Media.saveToLibraryAsync(raw.uri)
 setReady(false);setTorch(false);review(raw.uri);say("Saved to Photos")
 }catch{say("Could not save photo")}
 finally{sending.current=false}
 }
 if(!permission?.granted)return <SafeAreaView style={css.base}><View style={css.center}><Text style={css.brand}>OmniLens Studio</Text><Text style={css.text}>Enable the camera for live framing.</Text><Action label="Allow camera" onPress={()=>request()}/></View></SafeAreaView>
 return <SafeAreaView style={css.base}>
 <View style={css.row}><Text style={css.brand}>OmniLens</Text><Text style={css.text}>{status}</Text></View>
 <View style={css.stage}>
 {photo?<Image style={StyleSheet.absoluteFill} resizeMode="contain" source={{uri:photo}}/>:active&&<>
 <CameraView ref={camera} style={StyleSheet.absoluteFill} facing={front?"front":"back"} enableTorch={!front&&torch} zoom={cameraZoom} onCameraReady={()=>setReady(true)} onMountError={e=>say(e.message)}/>
 {reference&&<Image source={{uri:reference}} resizeMode="cover" style={[StyleSheet.absoluteFill,{opacity:alpha}]}/>}
 {grid&&([1,2].map(i=><View key={i} pointerEvents="none" style={StyleSheet.absoluteFill}><View style={{position:"absolute",top:i===1?"33.33%":"66.66%",height:1,width:"100%",backgroundColor:"#ffffff80"}}/><View style={{position:"absolute",left:i===1?"33.33%":"66.66%",width:1,height:"100%",backgroundColor:"#ffffff80"}}/></View>))}
 <Text style={css.hud}>{hud}</Text></>}
 </View>
 {photo?<Action label="Back to camera" onPress={()=>{review(undefined);say("1×  •  Original capture")}}/>:<>
 <View style={css.row}><Action label="Grid" selected={grid} onPress={()=>setGrid(!grid)}/><Action label="Guide" selected={!!reference} onPress={choose}/>{reference&&<Action label="Clear" onPress={()=>ref(undefined)}/>} {!front&&<Action label="Light" selected={torch} onPress={()=>setTorch(!torch)}/>}</View>
 {reference&&<View style={css.row}><Action label="Dim" onPress={()=>fade(opacity(alpha-0.1))}/><Text style={css.text}>{Math.round(alpha*100)}%</Text><Action label="Brighten" onPress={()=>fade(opacity(alpha+0.1))}/></View>}
 <View style={css.row}><Text style={css.text}>1×</Text><Pressable accessibilityLabel="Capture" accessibilityRole="button" disabled={!ready} onPress={shoot} style={css.shutter}/><Action label="Flip" onPress={()=>{setTorch(false);flip(!front)}}/></View></>}
 </SafeAreaView>
}
const css=StyleSheet.create({base:{flex:1,backgroundColor:"#0e1014"},brand:{fontSize:22,color:"white",fontWeight:"700"},text:{color:"white",fontSize:14},center:{flex:1,alignItems:"center",justifyContent:"center",gap:20},row:{padding:12,flexDirection:"row",justifyContent:"space-around",alignItems:"center"},stage:{flex:1,backgroundColor:"#000"},button:{backgroundColor:"#242830",padding:12,borderRadius:12},selected:{backgroundColor:"#90411f"},hud:{alignSelf:"center",margin:12,color:"white",backgroundColor:"#0009",padding:8},shutter:{borderRadius:40,borderColor:"#fff",borderWidth:4,width:72,height:72,backgroundColor:"#ff5a1f"}})
