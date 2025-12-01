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
            throw new RuntimeException("密码错误或账号禁用");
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

    // --- Profile ---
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

    // --- Admin Users ---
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

    // --- Categories ---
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

    @PostMapping("/albums/{id}/recycle")
    public void recycleAlbum(@PathVariable Long id) {
        Album a = albumRepo.findById(id).orElseThrow();
        User u = getCurrentUser();
        if (a.getUser().getId().equals(u.getId()) || u.getRole().equals("ROLE_ADMIN")) {
            a.setDeleted(true);
            a.setDeleteTime(LocalDateTime.now());
            albumRepo.save(a);
        }
    }

    // --- Photos ---
    @GetMapping("/albums/{id}/photos")
    public List<PhotoDto> getPhotos(@PathVariable Long id) {
        User u = getCurrentUser();
        Album a = albumRepo.findById(id).orElseThrow();
        return photoRepo.findByAlbumAndIsDeletedFalse(a).stream()
                .filter(p -> !"hidden".equals(p.getPermission()) || p.getUser().getId().equals(u.getId()) || u.getRole().equals("ROLE_ADMIN"))
                .map(p -> {
                    PhotoDto d = new PhotoDto();
                    d.setId(p.getId());
                    d.setUrl(p.getUrl());
                    d.setOriginalName(p.getOriginalName());
                    d.setPermission(p.getPermission());
                    d.setTags(p.getTags());
                    d.setUserId(p.getUser().getId());
                    d.setUserName(p.getUser().getUsername());
                    d.setUserAvatar(p.getUser().getAvatar());
                    d.setCreateTime(formatTime(p.getCreateTime()));

                    d.setCanDelete(p.getUser().getId().equals(u.getId()) || u.getRole().equals("ROLE_ADMIN"));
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

    // --- Recycle Bin ---
    @GetMapping("/recycle")
    public List<RecycleItemDto> getRecycleBin() {
        User u = getCurrentUser();
        List<RecycleItemDto> list = new ArrayList<>();
        albumRepo.findByUserAndIsDeletedTrue(u).forEach(a -> {
            RecycleItemDto d = new RecycleItemDto();
            d.id = a.getId();
            d.name = a.getName();
            d.type = "album";
            d.deleteTime = getTimeAgo(a.getDeleteTime());
            list.add(d);
        });
        photoRepo.findByUserAndIsDeletedTrue(u).forEach(p -> {
            RecycleItemDto d = new RecycleItemDto();
            d.id = p.getId();
            d.name = p.getOriginalName();
            d.type = "photo";
            d.deleteTime = getTimeAgo(p.getDeleteTime());
            d.originalUrl = p.getUrl();
            list.add(d);
        });
        return list;
    }

    @DeleteMapping("/recycle/all")
    public void clearRecycle() {
        User u = getCurrentUser();
        List<Photo> photos = photoRepo.findByUserAndIsDeletedTrue(u);
        photoRepo.deleteAll(photos);
        List<Album> albums = albumRepo.findByUserAndIsDeletedTrue(u);
        for (Album a : albums) {
            List<Photo> ap = photoRepo.findByAlbum(a);
            photoRepo.deleteAll(ap);
        }
        albumRepo.deleteAll(albums);
    }

    @PostMapping("/recycle/{type}/{id}/restore")
    public void restore(@PathVariable String type, @PathVariable Long id) {
        if ("album".equals(type)) {
            Album a = albumRepo.findById(id).orElseThrow();
            a.setDeleted(false);
            albumRepo.save(a);
        } else {
            Photo p = photoRepo.findById(id).orElseThrow();
            p.setDeleted(false);
            photoRepo.save(p);
        }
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

            // 权限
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
    static class RecycleItemDto {
        Long id;
        String name;
        String type;
        String deleteTime;
        String originalUrl;
    }

    @Data
    static class PostDto {
        Long id;
        String content;
        List<String> images;
        String username;
        String userAvatar;
        String timeAgo;
        int likeCount;
        int commentCount;
        boolean hasLiked;
        boolean canEdit;
        boolean canDelete; // 明确权限
        List<CommentDto> comments;
    }

    @Data
    static class CommentDto {
        Long id;
        String username;
        String content;
        String timeAgo;
        boolean canDelete; // 明确权限
    }

    @Data
    static class CategoryDto {
        Long id;
        String name;
        int albumCount;
        String createTime;
        boolean isSystem;
    }
}