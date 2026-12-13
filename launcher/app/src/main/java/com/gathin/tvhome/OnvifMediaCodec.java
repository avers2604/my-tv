package com.gathin.tvhome;

import java.io.*;
import java.net.*;
import java.nio.*;
import java.nio.charset.*;
import java.security.*;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import javax.xml.parsers.SAXParserFactory;
import org.xml.sax.*;
import org.xml.sax.helpers.DefaultHandler;

/** Strict bounded Media1 read-only SOAP codec. */
final class OnvifMediaCodec {
    static final int MAX_XML=65536;
    static final String SOAP=OnvifDiscoveryCodec.SOAP, DEVICE="http://www.onvif.org/ver10/device/wsdl",
        MEDIA="http://www.onvif.org/ver10/media/wsdl", TT="http://www.onvif.org/ver10/schema";
    private static final String WSSE="http://docs.oasis-open.org/wss/2004/01/oasis-200401-wss-wssecurity-secext-1.0.xsd",
        WSU="http://docs.oasis-open.org/wss/2004/01/oasis-200401-wss-wssecurity-utility-1.0.xsd";
    enum Operation {CAPABILITIES,PROFILES,STREAM}
    static String action(Operation op){
        switch(op){case CAPABILITIES:return DEVICE+"/GetCapabilities";case PROFILES:return MEDIA+"/GetProfiles";default:return MEDIA+"/GetStreamUri";}
    }
    static String esc(String s){return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;").replace("'","&apos;");}
    static boolean credential(String s){return s!=null&&s.length()<=128&&!s.matches("(?s).*[\\p{C}\\p{Zl}\\p{Zp}].*");}
    static boolean token(String s){return s!=null&&!s.isEmpty()&&s.length()<=128&&credential(s);}
    static String digest(byte[] nonce,String created,String password)throws Exception{
        MessageDigest sha=MessageDigest.getInstance("SHA-1");
        sha.update(nonce);sha.update(created.getBytes(StandardCharsets.UTF_8));sha.update(password.getBytes(StandardCharsets.UTF_8));
        return Base64.getEncoder().encodeToString(sha.digest());
    }
    static byte[] request(Operation op,String profile,String user,String password)throws Exception{
        if(!credential(user)||!credential(password)||(user.isEmpty()&&!password.isEmpty()))throw new IOException("Invalid credentials");
        String body;
        switch(op){
            case CAPABILITIES:body="<tds:GetCapabilities><tds:Category>Media</tds:Category></tds:GetCapabilities>";break;
            case PROFILES:body="<trt:GetProfiles/>";break;
            default:
                if(!token(profile))throw new IOException("Invalid profile");
                body="<trt:GetStreamUri><trt:StreamSetup><tt:Stream>RTP-Unicast</tt:Stream><tt:Transport><tt:Protocol>RTSP</tt:Protocol></tt:Transport></trt:StreamSetup><trt:ProfileToken>"+esc(profile)+"</trt:ProfileToken></trt:GetStreamUri>";
        }
        String header="";
        if(!user.isEmpty()){
            byte[] nonce=new byte[16];new SecureRandom().nextBytes(nonce);
            String created=Instant.now().truncatedTo(ChronoUnit.SECONDS).toString();
            header="<wsse:Security s:mustUnderstand=\"1\"><wsse:UsernameToken><wsse:Username>"+esc(user)+
                "</wsse:Username><wsse:Password Type=\"http://docs.oasis-open.org/wss/2004/01/oasis-200401-wss-username-token-profile-1.0#PasswordDigest\">"+
                digest(nonce,created,password)+"</wsse:Password><wsse:Nonce EncodingType=\"http://docs.oasis-open.org/wss/2004/01/oasis-200401-wss-soap-message-security-1.0#Base64Binary\">"+
                Base64.getEncoder().encodeToString(nonce)+"</wsse:Nonce><wsu:Created>"+created+"</wsu:Created></wsse:UsernameToken></wsse:Security>";
        }
        return ("<?xml version=\"1.0\" encoding=\"UTF-8\"?><s:Envelope xmlns:s=\""+SOAP+"\" xmlns:tds=\""+DEVICE+
            "\" xmlns:trt=\""+MEDIA+"\" xmlns:tt=\""+TT+"\" xmlns:wsse=\""+WSSE+"\" xmlns:wsu=\""+WSU+
            "\"><s:Header>"+header+"</s:Header><s:Body>"+body+"</s:Body></s:Envelope>").getBytes(StandardCharsets.UTF_8);
    }
    private static final class Node {
        final String ns,name,token;final List<Node> children=new ArrayList<>();final StringBuilder text=new StringBuilder();
        Node(String ns,String name,String token){this.ns=ns;this.name=name;this.token=token;}
        Node child(String ns,String name)throws IOException{
            Node found=null;
            for(Node child:children)if(ns.equals(child.ns)&&name.equals(child.name)){
                if(found!=null)throw new IOException("Duplicate element");found=child;
            }
            return found;
        }
        String value(){return children.isEmpty()?text.toString().trim():"";}
    }
    private static Node response(byte[] bytes,String ns,String name)throws Exception{
        if(bytes==null||bytes.length==0||bytes.length>MAX_XML)throw new IOException("XML bounds");
        String xml=StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString();
        if(xml.contains("<!")||xml.indexOf('\u0000')>=0)throw new IOException("XML declaration denied");
        SAXParserFactory factory=SAXParserFactory.newInstance();factory.setNamespaceAware(true);
        XMLReader reader=factory.newSAXParser().getXMLReader();
        final Node[] root={null};final Deque<Node> stack=new ArrayDeque<>();final int[] count={0};
        DefaultHandler handler=new DefaultHandler(){
            @Override public void startElement(String uri,String local,String q,Attributes attrs)throws SAXException{
                if(++count[0]>1024||stack.size()>=24||attrs.getLength()>32)throw new SAXException("XML bounds");
                Node node=new Node(uri,local,attrs.getValue("","token"));
                if(stack.isEmpty()){if(root[0]!=null)throw new SAXException("Root");root[0]=node;}else stack.peek().children.add(node);
                stack.push(node);
            }
            @Override public void characters(char[] ch,int start,int length)throws SAXException{
                if(stack.isEmpty())return;Node node=stack.peek();
                if(node.text.length()+length>4096)throw new SAXException("Text bounds");
                node.text.append(ch,start,length);
            }
            @Override public void endElement(String uri,String local,String q){stack.pop();}
            @Override public void error(SAXParseException e)throws SAXException{throw e;}
            @Override public void fatalError(SAXParseException e)throws SAXException{throw e;}
        };
        reader.setContentHandler(handler);reader.setErrorHandler(handler);
        reader.setEntityResolver((publicId,systemId)->{throw new SAXException("External entity denied");});
        reader.parse(new InputSource(new StringReader(xml)));
        Node envelope=root[0];
        if(envelope==null||!SOAP.equals(envelope.ns)||!"Envelope".equals(envelope.name))throw new IOException("Not SOAP");
        Node body=envelope.child(SOAP,"Body");
        if(body==null||body.children.size()!=1)throw new IOException("Invalid SOAP body");
        Node result=body.child(ns,name);if(result==null)throw new IOException("SOAP fault or wrong response");return result;
    }
    private static Node required(Node node,String ns,String name)throws IOException{
        Node found=node.child(ns,name);if(found==null)throw new IOException("Missing response element");return found;
    }
    static String mediaEndpoint(byte[] bytes,String host)throws Exception{
        Node caps=required(response(bytes,DEVICE,"GetCapabilitiesResponse"),DEVICE,"Capabilities");
        Node media=required(caps,TT,"Media");
        String endpoint=OnvifDiscoveryCodec.endpoint(required(media,TT,"XAddr").value(),InetAddress.getByName(host));
        if(endpoint==null)throw new IOException("Media endpoint denied");
        return endpoint;
    }
    static final class Profile {
        final String token,name,encoding;final int width,height;
        Profile(String token,String name,String encoding,int width,int height){this.token=token;this.name=name;this.encoding=encoding;this.width=width;this.height=height;}
        long pixels(){return width>0&&height>0?(long)width*height:Long.MAX_VALUE;}
    }
    private static String value(Node node,String ns,String name)throws IOException{
        Node child=node.child(ns,name);return child==null?"":child.value();
    }
    private static int dimension(String s){try{int n=Integer.parseInt(s);return n>0&&n<=8192?n:0;}catch(Exception invalid){return 0;}}
    static List<Profile> profiles(byte[] bytes)throws Exception{
        Node body=response(bytes,MEDIA,"GetProfilesResponse");List<Profile> result=new ArrayList<>();Set<String> seen=new HashSet<>();
        for(Node p:body.children){
            if(!MEDIA.equals(p.ns)||!"Profiles".equals(p.name)||!token(p.token)||!seen.add(p.token))continue;
            Node encoder=p.child(TT,"VideoEncoderConfiguration");if(encoder==null)continue;
            String name=value(p,TT,"Name"),encoding=value(encoder,TT,"Encoding");
            if(name.isEmpty()||name.length()>80||!credential(name))name="Profile "+(result.size()+1);
            if(!Arrays.asList("H264","H265","JPEG","MPEG4").contains(encoding))encoding="?";
            Node resolution=encoder.child(TT,"Resolution");
            result.add(new Profile(p.token,name,encoding,resolution==null?0:dimension(value(resolution,TT,"Width")),
                resolution==null?0:dimension(value(resolution,TT,"Height"))));
            if(result.size()>=16)break;
        }
        result.sort(Comparator.comparing((Profile p)->!"H264".equals(p.encoding)).thenComparingLong(Profile::pixels));
        return result;
    }
    static String stream(byte[] bytes,String host)throws Exception{
        Node media=required(response(bytes,MEDIA,"GetStreamUriResponse"),MEDIA,"MediaUri");
        String uri=required(media,TT,"Uri").value();
        if(uri.length()>512||!CameraProfile.validEndpoint(uri)||!host.equals(URI.create(uri).getHost()))throw new IOException("Stream endpoint denied");
        return uri;
    }
}
