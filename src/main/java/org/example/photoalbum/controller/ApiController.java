package org.example.photoalbum.controller;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.Data;
import org.example.photoalbum.entity.*;
import org.example.photoalbum.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
@CrossOrigin
public class ApiController {

    @Autowired
    private UserRepository userRepo;
    @Autowired
    private AlbumRepository albumRepo;
    @Autowired
    private CategoryRepository catRepo;
    @Autowired
    private PhotoRepository photoRepo;
    @Autowired
    private PostRepository postRepo;
    @Autowired
    private CommentRepository commentRepo;
    @Autowired
    private PostLikeRepository likeRepo;
    @Autowired
    private PasswordEncoder encoder;

    @Value("${app.upload.dir}")
    private String uploadDir;
    @Value("${app.jwt.secret}")
    private String secret;

    // --- Helpers ---
    private User getCurrentUser() {
        String name = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepo.findByUsername(name).orElseThrow();
    }

    private String saveFile(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) return null;
        Path path = Paths.get(uploadDir);
        if (!Files.exists(path)) Files.createDirectories(path);
        String fname = UUID.randomUUID() + "_" + file.getOriginalFilename();
        Files.copy(file.getInputStream(), path.resolve(fname), StandardCopyOption.REPLACE_EXISTING);
        return "/uploads/" + fname;
    }

    private String getTimeAgo(LocalDateTime time) {
        if (time == null) return "";
        Duration d = Duration.between(time, LocalDateTime.now());
        long sec = d.getSeconds();
        if (sec < 60) return "刚刚";
        if (sec < 3600) return (sec / 60) + "分钟前";
        if (sec < 86400) return (sec / 3600) + "小时前";
        return (sec / 86400) + "天前";
    }

    private String formatTime(LocalDateTime time) {
        return time.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    // --- Auth ---
    @PostMapping("/auth/login")
    public Map<String, Object> login(@RequestBody Map<String, String> req) {
        String login = req.get("username");
        User u = userRepo.findByUsernameOrEmail(login, login).orElseThrow(() -> new RuntimeException("用户不存在"));
        if (!encoder.matches(req.get("password"), u.getPassword()) || !u.isEnabled())
            throw new RuntimeException("密码错误");
        String token = Jwts.builder().setSubject(u.getUsername()).claim("role", u.getRole()).setExpiration(new Date(System.currentTimeMillis() + 86400000)).signWith(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8))).compact();
        return Map.of("token", token, "user", u);
    }

    @PostMapping("/auth/register")
    public User register(@RequestBody Map<String, String> req) {
        if (!req.get("password").equals(req.get("confirmPassword"))) throw new RuntimeException("密码不一致");
        User u = new User();
        u.setUsername(req.get("username"));
        u.setEmail(req.get("email"));
        u.setPhone(req.get("phone"));
        u.setPassword(encoder.encode(req.get("password")));
        u.setRole("ROLE_USER");
        if (userRepo.count() == 0) u.setRole("ROLE_ADMIN");
        return userRepo.save(u);
    }

    // --- Profile, Users, Categories (Same as before) ---
    @PutMapping("/users/profile")
    public User updateProfile(@RequestBody User form) {
        User u = getCurrentUser();
        u.setFirstName(form.getFirstName());
        u.setLastName(form.getLastName());
        u.setEmail(form.getEmail());
        u.setPhone(form.getPhone());
        u.setBio(form.getBio());
        return userRepo.save(u);
    }

    @PostMapping("/users/avatar")
    public User updateAvatar(@RequestParam MultipartFile file) throws IOException {
        User u = getCurrentUser();
        u.setAvatar(saveFile(file));
        return userRepo.save(u);
    }

    @PostMapping("/users/change-password")
    public void changePwd(@RequestBody Map<String, String> req) {
        User u = getCurrentUser();
        if (!encoder.matches(req.get("currentPassword"), u.getPassword())) throw new RuntimeException("原密码错误");
        u.setPassword(encoder.encode(req.get("newPassword")));
        userRepo.save(u);
    }

    @GetMapping("/admin/users")
    public List<User> getUsers() {
        return userRepo.findAll();
    }

    @PostMapping("/admin/users")
    public User addUser(@RequestBody User u) {
        u.setPassword(encoder.encode(u.getPassword()));
        return userRepo.save(u);
    }

    @PostMapping("/admin/users/{id}/status")
    public void toggleUser(@PathVariable Long id, @RequestParam boolean enabled) {
        User u = userRepo.findById(id).orElseThrow();
        u.setEnabled(enabled);
        userRepo.save(u);
    }

    @PostMapping("/admin/users/{id}/role")
    public void changeRole(@PathVariable Long id, @RequestParam String role) {
        User u = userRepo.findById(id).orElseThrow();
        u.setRole(role);
        userRepo.save(u);
    }

    @DeleteMapping("/admin/users/{id}")
    public void deleteUser(@PathVariable Long id) {
        userRepo.deleteById(id);
    }

    @GetMapping("/categories")
    public List<CategoryDto> getCategories() {
        return catRepo.findAll().stream().map(c -> {
            CategoryDto d = new CategoryDto();
            d.setId(c.getId());
            d.setName(c.getName());
            d.setSystem(c.isSystem());
            d.setCreateTime(c.getCreateTime().toString().split("T")[0]);
            d.setAlbumCount(albumRepo.countByCategoryAndIsDeletedFalse(c));
            return d;
        }).collect(Collectors.toList());
    }

    @PostMapping("/admin/categories")
    public Category addCat(@RequestParam String name) {
        Category c = new Category();
        c.setName(name);
        return catRepo.save(c);
    }

    @PutMapping("/admin/categories/{id}")
    public Category editCat(@PathVariable Long id, @RequestParam String name) {
        Category c = catRepo.findById(id).orElseThrow();
        c.setName(name);
        return catRepo.save(c);
    }

    @DeleteMapping("/admin/categories/{id}")
    public void delCat(@PathVariable Long id) {
        Category c = catRepo.findById(id).orElseThrow();
        if (c.isSystem()) throw new RuntimeException("不可删除");
        catRepo.delete(c);
    }

    // --- Albums ---
    @GetMapping("/albums")
    public List<AlbumDto> getAlbums(@RequestParam(required = false) Long categoryId) {
        List<Album> list = (categoryId != null) ? albumRepo.findByCategoryAndIsDeletedFalse(catRepo.findById(categoryId).orElseThrow()) : albumRepo.findByIsDeletedFalse();
        return list.stream().map(a -> {
            AlbumDto d = new AlbumDto();
            d.id = a.getId();
            d.name = a.getName();
            d.description = a.getDescription();
            d.coverUrl = a.getCoverUrl();
            d.userId = a.getUser().getId();
            d.userName = a.getUser().getUsername();
            d.photoCount = (int) photoRepo.findByAlbumAndIsDeletedFalse(a).size();
            return d;
        }).collect(Collectors.toList());
    }

    @PostMapping("/albums")
    public Album createAlbum(@RequestParam String name, @RequestParam String description, @RequestParam Long categoryId, @RequestParam(required = false) MultipartFile cover) throws IOException {
        Album a = new Album();
        a.setName(name);
        a.setDescription(description);
        a.setUser(getCurrentUser());
        a.setCategory(catRepo.findById(categoryId).orElseThrow());
        a.setCoverUrl(cover != null ? saveFile(cover) : "https://via.placeholder.com/300?text=Album");
        return albumRepo.save(a);
    }

    @PutMapping("/albums/{id}")
    public Album updateAlbum(@PathVariable Long id, @RequestParam String name, @RequestParam String description, @RequestParam Long categoryId, @RequestParam(required = false) MultipartFile cover) throws IOException {
        Album a = albumRepo.findById(id).orElseThrow();
        User u = getCurrentUser();
        if (!a.getUser().getId().equals(u.getId()) && !u.getRole().equals("ROLE_ADMIN"))
            throw new RuntimeException("无权");
        a.setName(name);
        a.setDescription(description);
        a.setCategory(catRepo.findById(categoryId).orElseThrow());
        if (cover != null) a.setCoverUrl(saveFile(cover));
        return albumRepo.save(a);
    }

    // 关键修改：删除相册时，把里面的所有图片也都标记为软删除
    @PostMapping("/albums/{id}/recycle")
    public void recycleAlbum(@PathVariable Long id) {
        Album a = albumRepo.findById(id).orElseThrow();
        User u = getCurrentUser();
        if (a.getUser().getId().equals(u.getId()) || u.getRole().equals("ROLE_ADMIN")) {
            a.setDeleted(true);
            a.setDeleteTime(LocalDateTime.now());
            // 软删除所有图片
            List<Photo> photos = photoRepo.findByAlbum(a);
            for (Photo p : photos) {
                if (!p.isDeleted()) { // 只有没删的才需要设置时间，避免覆盖旧的删除时间
                    p.setDeleted(true);
                    p.setDeleteTime(LocalDateTime.now());
                }
                // 注意：这里我们不重置照片的删除状态，只要相册删了，照片就算删了
            }
            photoRepo.saveAll(photos);
            albumRepo.save(a);
        }
    }

    // --- Photos ---
    @GetMapping("/albums/{id}/photos")
    public List<PhotoDto> getPhotos(@PathVariable Long id) {
        User u = getCurrentUser();
        Album a = albumRepo.findById(id).orElseThrow();
        // 只显示未删除的图片
        return photoRepo.findByAlbumAndIsDeletedFalse(a).stream()
                .filter(p -> !"hidden".equals(p.getPermission()) || p.getUser().getId().equals(u.getId()) || u.getRole().equals("ROLE_ADMIN"))
                .map(p -> {
                    PhotoDto d = new PhotoDto();
                    d.id = p.getId();
                    d.url = p.getUrl();
                    d.originalName = p.getOriginalName();
                    d.permission = p.getPermission();
                    d.tags = p.getTags();
                    d.userId = p.getUser().getId();
                    d.userName = p.getUser().getUsername();
                    d.userAvatar = p.getUser().getAvatar();
                    d.createTime = formatTime(p.getCreateTime());
                    d.canDelete = p.getUser().getId().equals(u.getId()) || u.getRole().equals("ROLE_ADMIN");
                    return d;
                }).collect(Collectors.toList());
    }

    @PostMapping("/photos")
    public void uploadPhotos(@RequestParam Long albumId, @RequestParam MultipartFile[] files, @RequestParam String permission, @RequestParam String tags) throws IOException {
        User u = getCurrentUser();
        Album a = albumRepo.findById(albumId).orElseThrow();
        for (MultipartFile f : files) {
            Photo p = new Photo();
            p.setAlbum(a);
            p.setUser(u);
            p.setPermission(permission);
            p.setTags(tags);
            p.setOriginalName(f.getOriginalFilename());
            p.setUrl(saveFile(f));
            photoRepo.save(p);
        }
    }

    @PutMapping("/photos/{id}")
    public Photo updatePhoto(@PathVariable Long id, @RequestBody Map<String, String> body) {
        Photo p = photoRepo.findById(id).orElseThrow();
        User u = getCurrentUser();
        if (!p.getUser().getId().equals(u.getId()) && !u.getRole().equals("ROLE_ADMIN"))
            throw new RuntimeException("无权");
        if (body.containsKey("permission")) p.setPermission(body.get("permission"));
        if (body.containsKey("tags")) p.setTags(body.get("tags"));
        return photoRepo.save(p);
    }

    @PostMapping("/photos/{id}/recycle")
    public void recyclePhoto(@PathVariable Long id) {
        Photo p = photoRepo.findById(id).orElseThrow();
        User u = getCurrentUser();
        if (p.getUser().getId().equals(u.getId()) || u.getRole().equals("ROLE_ADMIN")) {
            p.setDeleted(true);
            p.setDeleteTime(LocalDateTime.now());
            photoRepo.save(p);
        }
    }

    // --- Recycle Bin (Major Update) ---
    @GetMapping("/recycle")
    public RecycleBinView getRecycleBin() {
        User u = getCurrentUser();
        RecycleBinView view = new RecycleBinView();

        // 1. 获取所有已删除的相册
        List<Album> deletedAlbums = albumRepo.findByUserAndIsDeletedTrue(u);
        view.deletedAlbums = deletedAlbums.stream().map(a -> {
            RecycleAlbumItem item = new RecycleAlbumItem();
            item.id = a.getId();
            item.name = a.getName();
            item.deleteTime = getTimeAgo(a.getDeleteTime());
            item.coverUrl = a.getCoverUrl();
            // 获取该相册下所有的图片（无论图片是否之前被删，只要相册删了，它们都在回收站里）
            List<Photo> allPhotosInAlbum = photoRepo.findByAlbum(a);
            item.photos = allPhotosInAlbum.stream().map(p -> {
                RecyclePhotoItem pi = new RecyclePhotoItem();
                pi.id = p.getId();
                pi.name = p.getOriginalName();
                pi.url = p.getUrl();
                pi.deleteTime = getTimeAgo(p.getDeleteTime());
                pi.albumId = a.getId();
                return pi;
            }).collect(Collectors.toList());
            return item;
        }).collect(Collectors.toList());

        // 2. 获取“散落”的已删除图片（即：图片删了，但相册没删）
        List<Photo> loosePhotos = photoRepo.findByUserAndIsDeletedTrue(u);
        view.loosePhotos = loosePhotos.stream()
                .filter(p -> !p.getAlbum().isDeleted()) // 过滤掉那些相册也删了的，因为它们已经在上面展示了
                .map(p -> {
                    RecyclePhotoItem pi = new RecyclePhotoItem();
                    pi.id = p.getId();
                    pi.name = p.getOriginalName();
                    pi.url = p.getUrl();
                    pi.deleteTime = getTimeAgo(p.getDeleteTime());
                    return pi;
                }).collect(Collectors.toList());

        return view;
    }

    // 清空回收站
    @DeleteMapping("/recycle/all")
    public void clearRecycle() {
        User u = getCurrentUser();
        // 清理散落图片
        List<Photo> photos = photoRepo.findByUserAndIsDeletedTrue(u);
        photoRepo.deleteAll(photos);
        // 清理已删相册（级联清理里面的图片）
        List<Album> albums = albumRepo.findByUserAndIsDeletedTrue(u);
        for (Album a : albums) {
            List<Photo> allP = photoRepo.findByAlbum(a);
            photoRepo.deleteAll(allP);
        }
        albumRepo.deleteAll(albums);
    }

    // 恢复逻辑
    @PostMapping("/recycle/{type}/{id}/restore")
    public void restore(@PathVariable String type, @PathVariable Long id) {
        if ("album".equals(type)) {
            // 恢复相册：恢复相册 + 所有图片
            restoreAlbumAndPhotos(id);
        } else {
            // 恢复图片
            Photo p = photoRepo.findById(id).orElseThrow();
            if (p.getAlbum().isDeleted()) {
                // 特殊需求：如果相册已删除，恢复图片时，相册和其他图片也一起恢复
                restoreAlbumAndPhotos(p.getAlbum().getId());
            } else {
                // 相册没删，只恢复这张图
                p.setDeleted(false);
                photoRepo.save(p);
            }
        }
    }

    // 辅助：恢复相册及内容
    private void restoreAlbumAndPhotos(Long albumId) {
        Album a = albumRepo.findById(albumId).orElseThrow();
        a.setDeleted(false);
        albumRepo.save(a);
        List<Photo> photos = photoRepo.findByAlbum(a);
        for (Photo p : photos) p.setDeleted(false);
        photoRepo.saveAll(photos);
    }

    @DeleteMapping("/recycle/{type}/{id}")
    public void permDelete(@PathVariable String type, @PathVariable Long id) {
        if ("album".equals(type)) {
            Album a = albumRepo.findById(id).orElseThrow();
            List<Photo> ap = photoRepo.findByAlbum(a);
            photoRepo.deleteAll(ap);
            albumRepo.deleteById(id);
        } else photoRepo.deleteById(id);
    }

    // --- Community ---
    @GetMapping("/community/posts")
    public List<PostDto> getPosts() {
        User u = getCurrentUser();
        boolean isAdmin = u.getRole().equals("ROLE_ADMIN");
        return postRepo.findAllByOrderByCreateTimeDesc().stream().map(p -> {
            PostDto d = new PostDto();
            d.id = p.getId();
            d.content = p.getContent();
            d.images = p.getImageUrls() != null ? Arrays.asList(p.getImageUrls().split(",")) : new ArrayList<>();
            d.username = p.getUser().getUsername();
            d.userAvatar = p.getUser().getAvatar();
            d.timeAgo = getTimeAgo(p.getCreateTime());
            d.likeCount = p.getLikes().size();
            d.commentCount = p.getComments().size();
            d.hasLiked = likeRepo.findByUserAndPost(u, p).isPresent();
            boolean isAuthor = p.getUser().getId().equals(u.getId());
            d.setCanEdit(isAuthor);
            d.setCanDelete(isAuthor || isAdmin);
            d.comments = p.getComments().stream().map(c -> {
                CommentDto cd = new CommentDto();
                cd.id = c.getId();
                cd.username = c.getUser().getUsername();
                cd.content = c.getContent();
                cd.timeAgo = getTimeAgo(c.getCreateTime());
                boolean isCommentAuthor = c.getUser().getId().equals(u.getId());
                cd.setCanDelete(isCommentAuthor || isAuthor || isAdmin);
                return cd;
            }).collect(Collectors.toList());
            return d;
        }).collect(Collectors.toList());
    }

    @PostMapping("/community/posts")
    public void createPost(@RequestParam String content, @RequestParam(required = false) MultipartFile[] images) throws IOException {
        Post p = new Post();
        p.setContent(content);
        p.setUser(getCurrentUser());
        if (images != null && images.length > 0) {
            List<String> urls = new ArrayList<>();
            for (MultipartFile f : images) urls.add(saveFile(f));
            p.setImageUrls(String.join(",", urls));
        }
        postRepo.save(p);
    }

    @PutMapping("/community/posts/{id}")
    public void updatePost(@PathVariable Long id, @RequestParam String content, @RequestParam(required = false) MultipartFile[] images) throws IOException {
        Post p = postRepo.findById(id).orElseThrow();
        User u = getCurrentUser();
        if (!p.getUser().getId().equals(u.getId())) throw new RuntimeException("无权修改");
        p.setContent(content);
        if (images != null && images.length > 0) {
            List<String> urls = new ArrayList<>();
            for (MultipartFile f : images) urls.add(saveFile(f));
            p.setImageUrls(String.join(",", urls));
        }
        postRepo.save(p);
    }

    @DeleteMapping("/community/posts/{id}")
    public void delPost(@PathVariable Long id) {
        Post p = postRepo.findById(id).orElseThrow();
        User u = getCurrentUser();
        if (p.getUser().getId().equals(u.getId()) || u.getRole().equals("ROLE_ADMIN")) postRepo.deleteById(id);
        else throw new RuntimeException("无权");
    }

    @PostMapping("/community/posts/{id}/like")
    public void likePost(@PathVariable Long id) {
        User u = getCurrentUser();
        Post p = postRepo.findById(id).orElseThrow();
        if (likeRepo.findByUserAndPost(u, p).isEmpty()) {
            PostLike l = new PostLike();
            l.setUser(u);
            l.setPost(p);
            likeRepo.save(l);
        }
    }

    @PostMapping("/community/posts/{id}/comment")
    public void commentPost(@PathVariable Long id, @RequestParam String content) {
        Post p = postRepo.findById(id).orElseThrow();
        Comment c = new Comment();
        c.setContent(content);
        c.setUser(getCurrentUser());
        c.setPost(p);
        commentRepo.save(c);
    }

    @DeleteMapping("/community/comments/{id}")
    public void delComment(@PathVariable Long id) {
        Comment c = commentRepo.findById(id).orElseThrow();
        User u = getCurrentUser();
        boolean isCommentOwner = c.getUser().getId().equals(u.getId());
        boolean isPostOwner = c.getPost().getUser().getId().equals(u.getId());
        boolean isAdmin = u.getRole().equals("ROLE_ADMIN");
        if (isCommentOwner || isPostOwner || isAdmin) commentRepo.deleteById(id);
        else throw new RuntimeException("无权");
    }

    // --- DTOs ---
    @Data
    static class AlbumDto {
        Long id;
        String name;
        String description;
        String coverUrl;
        Long userId;
        String userName;
        int photoCount;
    }

    @Data
    static class PhotoDto {
        Long id;
        String url;
        String originalName;
        String permission;
        String tags;
        Long userId;
        String userName;
        String userAvatar;
        String createTime;
        boolean canDelete;
    }

    @Data
    static class PostDto {
        Long id;
        String content;
        List<String> images;
        String username;
        String userAvatar;
        String timeAgo;
        boolean isOwner;
        int likeCount;
        int commentCount;
        boolean hasLiked;
        boolean canEdit;
        boolean canDelete;
        List<CommentDto> comments;
    }

    @Data
    static class CommentDto {
        Long id;
        String username;
        String content;
        String timeAgo;
        boolean canDelete;
    }

    @Data
    static class CategoryDto {
        Long id;
        String name;
        int albumCount;
        String createTime;
        boolean isSystem;
    }

    // --- 新增：回收站专用结构 ---
    @Data
    static class RecycleBinView {
        List<RecycleAlbumItem> deletedAlbums; // 已删除的相册（及其内部图片）
        List<RecyclePhotoItem> loosePhotos;   // 未删除相册中被单独删除的图片
    }

    @Data
    static class RecycleAlbumItem {
        Long id;
        String name;
        String deleteTime;
        String coverUrl;
        List<RecyclePhotoItem> photos; // 相册内的图片
    }

    @Data
    static class RecyclePhotoItem {
        Long id;
        String name;
        String deleteTime;
        String url;
        Long albumId;
    }
}